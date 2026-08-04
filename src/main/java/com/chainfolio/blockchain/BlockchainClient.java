package com.chainfolio.blockchain;

import com.chainfolio.dto.TransactionDto;
import com.chainfolio.exception.BlockchainException;
import com.chainfolio.exception.RpcTimeoutException;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.math.BigInteger;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.Web3jService;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.Request;
import org.web3j.protocol.core.methods.response.EthGetBalance;
import org.web3j.utils.Numeric;

@Component
@RequiredArgsConstructor
@Slf4j
public class BlockchainClient {

    private static final List<String> TRANSFER_CATEGORIES = List.of("external", "erc20");

    private static final Pattern ADDRESS_PATTERN = Pattern.compile("0x[0-9a-fA-F]{40}");

    private final Web3j web3j;
    private final Web3jService web3jService;

    public BigInteger getEthBalance(String wallet) {
        try {
            EthGetBalance response =
                    web3j.ethGetBalance(wallet, DefaultBlockParameterName.LATEST).send();
            if (response.hasError()) {
                throw new BlockchainException(
                        "eth_getBalance failed for %s: %s"
                                .formatted(wallet, response.getError().getMessage()));
            }
            return response.getBalance();
        } catch (IOException e) {
            throw wrapIoException("Failed to fetch ETH balance for " + wallet, e);
        }
    }

    public List<RawTokenBalance> getTokenBalances(String wallet) {
        JsonNode result = callAlchemy("alchemy_getTokenBalances", List.of(wallet));
        List<RawTokenBalance> balances = new ArrayList<>();

        for (JsonNode entry : result.path("tokenBalances")) {
            BigInteger rawBalance = Numeric.decodeQuantity(entry.path("tokenBalance").asText("0x0"));
            if (rawBalance.equals(BigInteger.ZERO)) {
                continue;
            }

            String contractAddress = entry.path("contractAddress").asText();
            try {
                JsonNode metadata = callAlchemy("alchemy_getTokenMetadata", List.of(contractAddress));
                String symbol = metadata.path("symbol").asText("");
                int decimals = metadata.path("decimals").asInt(18);

                balances.add(new RawTokenBalance(contractAddress, symbol, rawBalance, decimals));
            } catch (BlockchainException e) {
                log.warn("Skipping token {} for wallet {}: {}", contractAddress, wallet, e.getMessage());
            }
        }

        return balances;
    }

    public List<TransactionDto> getTransactions(String wallet) {
        List<TransactionDto> transfers = new ArrayList<>();
        transfers.addAll(fetchAssetTransfers("fromAddress", wallet));
        transfers.addAll(fetchAssetTransfers("toAddress", wallet));

        return transfers.stream()
                .sorted(Comparator.comparing(TransactionDto::blockNumber).reversed())
                .toList();
    }

    public String getLatestBlock() {
        try {
            return web3j.ethBlockNumber().send().getBlockNumber().toString();
        } catch (IOException e) {
            throw wrapIoException("Failed to fetch latest block", e);
        }
    }

    public boolean isValidAddress(String wallet) {
        return wallet != null && ADDRESS_PATTERN.matcher(wallet).matches();
    }

    private List<TransactionDto> fetchAssetTransfers(String addressParam, String wallet) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("fromBlock", "0x0");
        params.put("toBlock", "latest");
        params.put("category", TRANSFER_CATEGORIES);
        params.put("maxCount", "0x19");
        params.put("order", "desc");
        params.put(addressParam, wallet);

        JsonNode result = callAlchemy("alchemy_getAssetTransfers", List.of(params));
        List<TransactionDto> transfers = new ArrayList<>();
        for (JsonNode transfer : result.path("transfers")) {
            transfers.add(
                    new TransactionDto(
                            transfer.path("hash").asText(null),
                            transfer.path("from").asText(null),
                            transfer.path("to").asText(null),
                            transfer.path("asset").asText(null),
                            transfer.path("value").isNumber() ? transfer.path("value").decimalValue() : null,
                            Numeric.decodeQuantity(transfer.path("blockNum").asText("0x0"))));
        }
        return transfers;
    }

    private JsonNode callAlchemy(String method, List<Object> params) {
        try {
            Request<Object, AlchemyJsonResponse> request =
                    new Request<>(method, params, web3jService, AlchemyJsonResponse.class);
            AlchemyJsonResponse response = request.send();
            if (response.hasError()) {
                throw new BlockchainException(
                        "%s failed: %s".formatted(method, response.getError().getMessage()));
            }
            return response.getResult();
        } catch (IOException e) {
            throw wrapIoException("Failed to call " + method, e);
        }
    }

    private BlockchainException wrapIoException(String message, IOException e) {
        if (e instanceof SocketTimeoutException) {
            return new RpcTimeoutException(message, e);
        }
        return new BlockchainException(message, e);
    }
}
