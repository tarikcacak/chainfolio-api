# Prompt: Update Chainfolio UI for CoinGecko pricing + token details

Paste this into your Next.js project's coding agent. It only covers what changed in the backend
since the UI was built — not a full re-scaffold.

---

The Chainfolio backend added CoinGecko-powered USD pricing and a new token details endpoint.
Update the existing UI to use the new data. No new pages are required except the token details
page described below.

## 1. Token balances gained two fields: `name` and `iconUrl`

`TokenBalance` (wherever it appears — portfolio lookup, refresh response) now looks like:

```ts
interface TokenBalance {
  id: string;
  symbol: string;
  name: string | null;       // NEW
  contract: string;
  balance: number;
  priceUsd: number | null;
  valueUsd: number | null;
  iconUrl: string | null;    // NEW
}
```

**Important caveat — `name`/`iconUrl` are not always present**: they come from CoinGecko live
at refresh time and are **not stored in the database**. Practical effect:
- Present on the response from `POST /api/v1/portfolio/{wallet}/refresh`
- Always `null` on `GET /api/v1/portfolio/{wallet}` and `/history` (cached reads straight from
  the DB)

So the token list UI must handle `name`/`iconUrl` being `null` gracefully at all times — fall
back to `symbol` for the label and a placeholder/generic icon when `iconUrl` is null. Don't
assume a fresh refresh has just happened.

Also: not every token has a price. Many small/spam tokens have no CoinGecko listing at all —
`priceUsd`, `valueUsd`, `name`, and `iconUrl` will be `null` together for those. Show "—" for
missing price/value like before; now also just show the symbol with a placeholder icon when
name/icon are missing, don't show a broken image or empty string.

## 2. New endpoint: token details page

`GET /api/v1/tokens/{contract}` — full CoinGecko market data for one token, fetched fresh on
every call (not cached, not persisted). Build a token details view/page that:
- Is reachable by clicking a token row in the portfolio list (route on `contract`, e.g.
  `/token/[contract]`)
- Calls this endpoint and renders the fields below

```ts
interface TokenDetails {
  contract: string;
  symbol: string;
  name: string;
  iconUrl: string;
  priceUsd: number;
  marketCap: number | null;
  marketCapRank: number | null;
  fullyDilutedValuation: number | null;
  totalVolume: number | null;
  high24h: number | null;
  low24h: number | null;
  priceChange24h: number | null;
  priceChangePercentage24h: number | null;
  marketCapChange24h: number | null;
  marketCapChangePercentage24h: number | null;
  circulatingSupply: number | null;
  totalSupply: number | null;
  maxSupply: number | null;       // often null — not every token has a max supply
  ath: number | null;
  athChangePercentage: number | null;
  athDate: string | null;         // ISO-8601
  atl: number | null;
  atlChangePercentage: number | null;
  atlDate: string | null;         // ISO-8601
  lastUpdated: string | null;     // ISO-8601
}
```

Suggested layout: header with icon + name + symbol + current price, a 24h stat row
(high/low/change %), a market stats section (market cap + rank, FDV, volume, circulating/total/
max supply), and an ATH/ATL section (value + date + % from current, for both).

This endpoint returns **404** if the contract has no CoinGecko listing — this is a normal,
expected outcome for obscure/spam tokens, not a bug. Show a clear "not listed on CoinGecko, no
market data available" empty state, not a generic error page. It's reachable for *any* valid
contract address a user might land on, including ones not currently in their own portfolio.

## 3. New error codes

Add these to whatever handles `ErrorResponse.error` today:

| HTTP | `error` | Meaning | Suggested UI treatment |
|---|---|---|---|
| 404 | `TOKEN_NOT_FOUND` | Contract has no CoinGecko listing | Empty state on the details page, not an error toast |
| 502 | `COINGECKO_UNAVAILABLE` | CoinGecko API unreachable | Same toast treatment as `ALCHEMY_UNAVAILABLE` — "pricing provider unavailable, try again shortly" |

## 4. Portfolio total value

Unchanged in shape, but now actually populated: `PortfolioSnapshotSummary.totalUsd` (from
`/history`) reflects real CoinGecko pricing. It can still be `null` if nothing in the wallet
could be priced — keep existing null-handling.
