package com.chainfolio.blockchain.pricing;

import java.util.List;

record SymbolPriceResult(String symbol, List<PriceEntry> prices, PriceError error) {}
