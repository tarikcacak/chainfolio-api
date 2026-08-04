package com.chainfolio.blockchain.pricing;

import java.util.List;

record TokenPriceResult(String network, String address, List<PriceEntry> prices, PriceError error) {}
