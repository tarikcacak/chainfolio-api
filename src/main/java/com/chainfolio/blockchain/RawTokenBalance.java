package com.chainfolio.blockchain;

import java.math.BigInteger;

public record RawTokenBalance(String contractAddress, String symbol, BigInteger rawBalance, int decimals) {}
