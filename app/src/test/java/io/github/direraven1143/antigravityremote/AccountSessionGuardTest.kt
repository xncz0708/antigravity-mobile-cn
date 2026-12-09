package io.github.direraven1143.antigravityremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountSessionGuardTest {

    @Test
    fun extractsAccountIndexFromPortalAndAuthUrls() {
        assertEquals(1, AccountSessionGuard.extractAccountIndex("https://antigravity.google.com/u/1/"))
        assertEquals(2, AccountSessionGuard.extractAccountIndex("https://antigravity.google.com/u/2/r/abc?foo=bar"))
        assertEquals(3, AccountSessionGuard.extractAccountIndex("https://accounts.google.com/ServiceLogin?authuser=3"))
        assertNull(AccountSessionGuard.extractAccountIndex("https://example.com/u/1/"))
    }

    @Test
    fun normalizesPortalRootAndDefaultZeroToLockedAccountIndex() {
        assertEquals(
            "https://antigravity.google.com/u/2/",
            AccountSessionGuard.normalizePortalUrl("https://antigravity.google.com/", lockedIndex = 2)
        )
        assertEquals(
            "https://antigravity.google.com/u/2/r/session-1",
            AccountSessionGuard.normalizePortalUrl(
                "https://antigravity.google.com/u/0/r/session-1?authuser=0",
                lockedIndex = 2
            )
        )
    }

    @Test
    fun evaluateNavigationProtectsLockedIndexAndLeavesForeignSignInAlone() {
        val redirect = AccountSessionGuard.evaluateNavigation(
            url = "https://antigravity.google.com/u/0/",
            lockedIndex = 1,
            isRedirect = false,
            pendingAccountSwitch = false
        )
        assertTrue(redirect is NavDecision.REDIRECT)
        assertEquals("https://antigravity.google.com/u/1/", (redirect as NavDecision.REDIRECT).targetUrl)

        val serverRedirect = AccountSessionGuard.evaluateNavigation(
            url = "https://antigravity.google.com/u/0/r/session-1",
            lockedIndex = 2,
            isRedirect = true,
            pendingAccountSwitch = false
        )
        assertTrue(serverRedirect is NavDecision.REDIRECT)
        assertEquals("https://antigravity.google.com/u/2/r/session-1", (serverRedirect as NavDecision.REDIRECT).targetUrl)

        val switching = AccountSessionGuard.evaluateNavigation(
            url = "https://antigravity.google.com/u/0/",
            lockedIndex = 1,
            isRedirect = false,
            pendingAccountSwitch = true
        )
        assertEquals(NavDecision.ALLOW, switching)

        val foreignMail = "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmail.google.com%2F"
        assertEquals(
            NavDecision.ALLOW,
            AccountSessionGuard.evaluateNavigation(
                url = foreignMail,
                lockedIndex = 2,
                isRedirect = false,
                pendingAccountSwitch = false
            )
        )
    }

    @Test
    fun buildSessionLockJsTargetsPortalHostOnly() {
        val js = AccountSessionGuard.buildSessionLockJs(2)
        assertTrue(js.contains("antigravity.google.com"))
        assertTrue(js.contains("window.__agyLockedSessionIndex = idx"))
        assertTrue(js.contains("var idx = 2;"))
    }
}
