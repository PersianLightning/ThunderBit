# ThunderBit

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![GitHub Release](https://badgen.net/github/release/PersianLightning/ThunderBit/?color=yellow)](https://github.com/PersianLightning/ThunderBit/releases/latest)

**ThunderBit** is an open-source, self-custodial Android remote control for Bitcoin Lightning nodes, maintained by **Ali2k** under **PersianLightning** ([thunderbit.persianlightning.com](https://thunderbit.persianlightning.com)).

ThunderBit is a fork of upstream [BitBanana](https://github.com/michaelWuensch/BitBanana) by Michael Wuensch (which itself forked from Zap Android). All upstream MIT attribution and core node-management capabilities are preserved.

## Key Additions in ThunderBit

- **XBT & mXBT Display Units**: First-class selectable `XBT` and `mXBT` units alongside `BTC`, `mBTC`, `bit`, and `sat`, with full fiat conversion support.
- **`mempool.guide` Defaults**: Pre-configured with `https://mempool.guide` as the sole default provider for block explorer, exchange rates (with fractional-rate precision fix), and fee estimation—with full support for **Custom** self-hosted instances and **Internal** node fee estimation.
- **Core Lightning (CLN) Internal Fee Estimation**: Native on-chain fee estimation via CLN `feerates` (`PERKB`) RPC.
- **CLN TEOS Watchtower Management**: Manage TEOS `watchtower-plugin` towers directly from ThunderBit using an optional per-node `CLN REST URL` (`clnrest`) and `Rune` (supports `listtowers`, `gettowerinfo`, `registertower`, `pingtower`, `retrytower`, and `abandontower`, over clearnet or Tor `.onion`).
- **BOLT12 Offer Resilience**: Guards against undecodable BOLT12 offers so a single incompatible offer never blocks wallet load on CLN.
- **NodeX (L2L) Liquidity Swaps**: Channel help links directly to [NodeX (L2L)](https://nodex.kilombino.com/l2l) for Lightning liquidity swaps.

## Core Features

- **Multi-Backend Support**: Core Lightning (gRPC + optional `clnrest` for TEOS), LND (gRPC), Nostr Wallet Connect, and LndHub.
- **Node & Channel Management**: Manage multiple nodes, peers, channels, routing policies, routing summaries, UTXOs (Coin Control), watchtowers, and BOLT12 offers.
- **Payments**: On-chain & Lightning send/receive, Lightning Addresses, LNURL (pay, withdraw, auth, channel), Keysend, NFC, transaction filters, and labels.
- **Security & Privacy**: 100% self-custodial, zero telemetry ([PRIVACY.md](PRIVACY.md)), built-in Tor support, VPN automation, PIN/password lock, emergency PIN/password, Stealth Mode, screen-recording protection, and encrypted backups.
- **Multi-Language & RTL**: Full right-to-left (RTL) support including Persian (`fa`) and Arabic.

## Reproducible Builds & F-Droid Readiness

ThunderBit is designed for verifiable, reproducible builds with zero proprietary dependencies and dependency metadata disabled (`dependenciesInfo` off). See [docs/REPRODUCE.md](docs/REPRODUCE.md) and the `reproducible-builds/` directory for verification instructions.

## Links & Support

- **Website**: [https://thunderbit.persianlightning.com](https://thunderbit.persianlightning.com)
- **Source & Releases**: [https://github.com/PersianLightning/ThunderBit](https://github.com/PersianLightning/ThunderBit)
- **Bug Reports & Issues**: [https://github.com/PersianLightning/ThunderBit/issues](https://github.com/PersianLightning/ThunderBit/issues)
- **Privacy Notice**: [PRIVACY.md](PRIVACY.md)

## Maintainer & License

ThunderBit is authored and maintained by **Ali2k** ([github.com/Ali2kCom](https://github.com/Ali2kCom)) and published under the **PersianLightning** organization ([github.com/PersianLightning/ThunderBit](https://github.com/PersianLightning/ThunderBit)).

ThunderBit is released under the **MIT License** — see [LICENSE](LICENSE).
Based on [BitBanana](https://github.com/michaelWuensch/BitBanana) (Copyright © 2019–present Michael Wuensch) and Zap Android (Copyright © 2019–present Jack Mallers).
