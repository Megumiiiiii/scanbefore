package com.scanbefore.wallet

import java.net.URI

/**
 * The identity ScanBefore shows inside the wallet's authorization sheet.
 *
 * Mobile Wallet Adapter 2.0 is strict about the two URIs:
 *  - `identityUri` must be an absolute URI (it identifies the dApp), while
 *  - `iconUri` must be RELATIVE. `MobileWalletAdapterClient.authorize()` checks
 *    `iconRelativeUri.isRelative()` and throws
 *    `IllegalArgumentException("If non-null, iconRelativeUri must be a relative Uri")`
 *    for anything with a scheme.
 *
 * Keeping both values here (instead of inline in [WalletRepository]) lets a JVM
 * unit test enforce the rule without an Android device.
 */
object MwaIdentity {

    const val NAME: String = "ScanBefore"

    /** Absolute: the wallet shows this as the dApp's origin. */
    const val IDENTITY_URI: String = "https://scanbefore.app"

    /** Relative on purpose: MWA resolves it against [IDENTITY_URI]. Never add a scheme. */
    const val ICON_URI: String = "icon.png"

    fun iconIsRelative(): Boolean = !URI(ICON_URI).isAbsolute

    fun identityIsAbsolute(): Boolean = URI(IDENTITY_URI).isAbsolute
}
