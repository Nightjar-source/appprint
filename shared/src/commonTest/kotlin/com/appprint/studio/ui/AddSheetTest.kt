package com.appprint.studio.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Regression for «adding a sheet after the first one needs two taps».
 *
 * `pageCount` is `max(cardPages, forcedPages)`. The old `forcedPages + 1` was absorbed by the
 * card-derived page count, so the first tap changed only `forcedPages` and rendered no sheet.
 */
class AddSheetTest {

    @Test
    fun first_tap_adds_a_page() {
        val after = TabatiUiState().withAddedSheet()
        assertEquals(2, after.pageCount, "one tap must produce page 2")
        assertEquals(1, after.activePage, "the new sheet must become the active page")
    }

    @Test
    fun every_following_tap_adds_exactly_one_page() {
        var state = TabatiUiState()
        repeat(5) { tap ->
            state = state.withAddedSheet()
            assertEquals(tap + 2, state.pageCount, "tap ${tap + 1} must add exactly one page")
            assertEquals(tap + 1, state.activePage)
        }
    }

    @Test
    fun a_card_on_the_first_page_no_longer_swallows_the_first_tap() {
        // The exact reported case: one page containing cards, forcedPages still 0.
        val card = com.appprint.studio.core.model.CardItem(
            id = 1L,
            typeKey = "national",
            name = "بطاقة",
            baseWidthMm = 85f,
            baseHeightMm = 55f,
            widthMm = 85f,
            heightMm = 55f,
        )
        val state = TabatiUiState(cards = listOf(card))
        assertEquals(1, state.pageCount)
        assertEquals(2, state.withAddedSheet().pageCount)
    }
}
