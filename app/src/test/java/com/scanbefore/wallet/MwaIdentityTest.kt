package com.scanbefore.wallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

/**
 * Guards the MWA 2.0 identity rule that made connect() throw before this fix:
 * MobileWalletAdapterClient.authorize() rejects a non-relative iconUri.
 */
class MwaIdentityTest {

    @Test
    fun `icon uri is relative`() {
        val icon = URI(MwaIdentity.ICON_URI)
        assertFalse("iconUri must not be absolute: ${MwaIdentity.ICON_URI}", icon.isAbsolute)
        assertNull("iconUri must not carry a scheme", icon.scheme)
        assertNull("iconUri must not carry a host", icon.host)
        assertFalse("iconUri must not start with a slash", MwaIdentity.ICON_URI.startsWith("/"))
        assertFalse("iconUri must not be a full URL", MwaIdentity.ICON_URI.contains("://"))
        assertTrue(MwaIdentity.iconIsRelative())
    }

    @Test
    fun `identity uri stays absolute https`() {
        val identity = URI(MwaIdentity.IDENTITY_URI)
        assertTrue("identityUri must be absolute", identity.isAbsolute)
        assertEquals("https", identity.scheme)
        assertEquals("scanbefore.app", identity.host)
        assertTrue(MwaIdentity.identityIsAbsolute())
    }
}
