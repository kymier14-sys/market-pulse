package com.marketpulse.launcher.domain

object Watchlist {
    private fun fx(symbol: String, decimals: Int = 5) =
        Instrument(symbol, symbol, AssetClass.FOREX, decimals)

    private fun crypto(symbol: String) =
        Instrument(symbol, symbol, AssetClass.CRYPTO, 2)

    val instruments: List<Instrument> = listOf(
        Instrument(
            label = "NAS100",
            sourceSymbol = "USTEC",
            assetClass = AssetClass.INDEX,
            decimals = 2,
            note = "Price data: USTEC (US Tech 100). The NAS100 source symbol has no daily bars on the feed.",
        ),
        Instrument("US30", "US30", AssetClass.INDEX, 2),

        // Forex majors
        fx("EURUSD"),
        fx("GBPUSD"),
        fx("USDJPY", 3),
        fx("AUDUSD"),
        fx("USDCAD"),
        fx("USDCHF"),
        fx("NZDUSD"),

        // Forex crosses
        fx("EURJPY", 3),
        fx("GBPJPY", 3),
        fx("EURGBP"),
        fx("EURCHF"),
        fx("EURAUD"),
        fx("EURCAD"),
        fx("EURNZD"),
        fx("GBPCHF"),
        fx("GBPAUD"),
        fx("GBPCAD"),
        fx("GBPNZD"),
        fx("AUDJPY", 3),
        fx("CADJPY", 3),
        fx("CHFJPY", 3),
        fx("NZDJPY", 3),
        fx("AUDCAD"),
        fx("AUDNZD"),

        // Forex exotics
        fx("USDMXN", 4),
        fx("USDZAR", 4),
        fx("USDTRY", 4),
        fx("USDCNH", 4),
        fx("USDSEK", 4),
        fx("USDNOK", 4),
        fx("EURPLN", 4),

        // Crypto
        crypto("BTCUSD"),
        crypto("ETHUSD"),
        crypto("SOLUSD"),
        crypto("XRPUSD"),
        crypto("BNBUSD"),
        crypto("LTCUSD"),
        crypto("BCHUSD"),
    )

    val byLabel: Map<String, Instrument> = instruments.associateBy { it.label }
}
