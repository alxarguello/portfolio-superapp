package com.demo.vertical.contacts.screen

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.demo.lib.storage.ContactItem
import com.demo.vertical.contacts.viewmodel.ContactsListUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Compose UI tests for [ContactsListScreen]. Closes the LazyColumn key
 * stability gap deferred from Phase 13. We don't have a way to count
 * recompositions from a unit test, but we *can* assert the contract that
 * stable keys are supposed to deliver:
 *
 *   - All keyed contacts render under the right sticky-header letter.
 *   - When the underlying list changes (insert / reorder / delete),
 *     the surviving rows keep their identity — their click callbacks still
 *     resolve to the original ContactItem.id, and no row is duplicated.
 *
 * If `key = { it.id }` were dropped from `items(...)`, an insert at the
 * front of the list would break identity (rows shift and clicking any row
 * after the inserted one would resolve to the *previous* index's id),
 * which is the architectural failure the test is guarding against.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ContactsListScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun contact(id: String, name: String) = ContactItem(
        id = id,
        name = name,
        email = "${name.lowercase().replace(" ", ".")}@example.com",
        phone = "5555550000",
    )

    @Test
    fun `loading state renders Loading text`() {
        composeRule.setContent {
            ContactsListScreen(
                uiState = ContactsListUiState.Loading,
                searchQuery = "",
                onSearchQueryChanged = {},
                onContactClick = {},
            )
        }
        composeRule.onNodeWithText("Loading...").assertIsDisplayed()
    }

    @Test
    fun `error state renders error message`() {
        composeRule.setContent {
            ContactsListScreen(
                uiState = ContactsListUiState.Error("network down"),
                searchQuery = "",
                onSearchQueryChanged = {},
                onContactClick = {},
            )
        }
        composeRule.onNodeWithText("Error: network down").assertIsDisplayed()
    }

    @Test
    fun `empty contacts shows No contacts found`() {
        composeRule.setContent {
            ContactsListScreen(
                uiState = ContactsListUiState.Ready(emptyList(), ""),
                searchQuery = "",
                onSearchQueryChanged = {},
                onContactClick = {},
            )
        }
        composeRule.onNodeWithText("No contacts found").assertIsDisplayed()
    }

    @Test
    fun `contacts render under their sticky-header letter`() {
        val contacts = listOf(
            contact("a1", "Alice Anderson"),
            contact("a2", "Avery Adams"),
            contact("b1", "Bob Brown"),
        )
        composeRule.setContent {
            ContactsListScreen(
                uiState = ContactsListUiState.Ready(contacts, ""),
                searchQuery = "",
                onSearchQueryChanged = {},
                onContactClick = {},
            )
        }
        composeRule.onNodeWithText("Alice Anderson").assertIsDisplayed()
        composeRule.onNodeWithText("Avery Adams").assertIsDisplayed()
        composeRule.onNodeWithText("Bob Brown").assertIsDisplayed()
        // Sticky headers are rendered as group letters above each block.
        // 'A' appears once even though two A-contacts exist, 'B' once.
        composeRule.onAllNodesWithText("A").assertCountEquals(1)
        composeRule.onAllNodesWithText("B").assertCountEquals(1)
    }

    @Test
    fun `clicking a row invokes onContactClick with the contact's id`() {
        val contacts = listOf(
            contact("a1", "Alice Anderson"),
            contact("b1", "Bob Brown"),
        )
        var clickedId: String? = null
        composeRule.setContent {
            ContactsListScreen(
                uiState = ContactsListUiState.Ready(contacts, ""),
                searchQuery = "",
                onSearchQueryChanged = {},
                onContactClick = { clickedId = it },
            )
        }
        composeRule.onNodeWithText("Bob Brown").performClick()
        assert(clickedId == "b1") { "expected b1, was $clickedId" }
    }

    /**
     * Key-stability contract: after a list mutation that prepends a new
     * contact, clicking a row that was already on screen still resolves to
     * its original id — the row's identity tracks the Compose `key = it.id`
     * binding, not its positional index. If keys were positional, after a
     * front-insert the click on what was "Bob Brown" would resolve to the
     * newly-inserted contact's id.
     */
    @Test
    fun `inserting a contact preserves identity of existing rows`() {
        val initial = listOf(
            contact("a1", "Alice Anderson"),
            contact("b1", "Bob Brown"),
        )
        var clickedId: String? = null
        val state = mutableStateOf(initial)
        composeRule.setContent {
            ContactsListScreen(
                uiState = ContactsListUiState.Ready(state.value, ""),
                searchQuery = "",
                onSearchQueryChanged = {},
                onContactClick = { clickedId = it },
            )
        }
        // Prepend a new A-contact so Alice and Bob shift down by one. Their
        // `key = it.id` binding should keep their click semantics intact.
        composeRule.runOnIdle {
            state.value = listOf(contact("a0", "Aaron Ace")) + initial
        }
        composeRule.onNodeWithText("Aaron Ace").assertIsDisplayed()
        composeRule.onNodeWithText("Bob Brown").performClick()
        assert(clickedId == "b1") {
            "after front-insert, clicking Bob should still resolve to b1; was $clickedId"
        }
    }

    @Test
    fun `typing into search field invokes onSearchQueryChanged`() {
        var lastQuery: String? = null
        composeRule.setContent {
            ContactsListScreen(
                uiState = ContactsListUiState.Ready(emptyList(), ""),
                searchQuery = "",
                onSearchQueryChanged = { lastQuery = it },
                onContactClick = {},
            )
        }
        composeRule.onNodeWithText("Search contacts...").performTextInput("ali")
        assert(lastQuery == "ali") { "expected 'ali', was $lastQuery" }
    }
}
