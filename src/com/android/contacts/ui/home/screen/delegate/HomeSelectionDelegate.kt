package com.android.contacts.ui.home.screen.delegate

import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.ui.home.screen.HomeStateHolder
import com.android.contacts.ui.home.screen.model.HomeAction
import com.android.contacts.ui.home.screen.model.HomeContentState
import com.android.contacts.ui.home.screen.model.HomeEffect
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

internal interface HomeSelectionDelegate {

    fun bind(content: StateFlow<HomeContentState>)

    fun onAction(action: HomeAction.Selection)

    fun onContactClick(key: ContactItemKey): Boolean

    fun clear()
}

internal class HomeSelectionDelegateImpl @Inject constructor(
    private val holder: HomeStateHolder,
) : HomeSelectionDelegate {

    private var content: StateFlow<HomeContentState>? = null

    private val contacts: List<ContactItem>
        get() = (content?.value as? HomeContentState.Ready)?.contacts.orEmpty()

    override fun bind(content: StateFlow<HomeContentState>) {
        if (this.content != null) return
        this.content = content
    }

    override fun onAction(action: HomeAction.Selection) {
        when (action) {
            is HomeAction.Selection.ContactLongClicked -> toggle(action.key)
            HomeAction.Selection.CancelClicked -> clear()
            HomeAction.Selection.SelectAllClicked -> selectAll()
            HomeAction.Selection.ShareClicked -> onShareClick()
            HomeAction.Selection.DeleteClicked -> onDeleteClick()
            HomeAction.Selection.DeletionFinished -> clear()
            HomeAction.Selection.LinkClicked -> onLinkClick()
        }
    }

    override fun onContactClick(key: ContactItemKey): Boolean {
        if (selectedKeys().isEmpty()) return false
        toggle(key)
        return true
    }

    override fun clear() {
        holder.update { it.copy(selectedKeys = emptySet()) }
    }

    private fun toggle(key: ContactItemKey) {
        val selectedKeys = selectedKeys()
        holder.update { state ->
            state.copy(
                selectedKeys = when (key) {
                    in selectedKeys -> selectedKeys - key
                    else -> selectedKeys + key
                },
            )
        }
    }

    private fun selectAll() {
        val contacts = contacts
        if (contacts.isEmpty()) return
        holder.update { state ->
            state.copy(
                selectedKeys = contacts.mapTo(mutableSetOf()) { it.key },
            )
        }
    }

    private fun onShareClick() {
        val selectedKeys = holder.state.value.selectedKeys
        val lookupKeys = contacts
            .filter { it.key in selectedKeys }
            .mapNotNull { it.lookupKey }
        if (lookupKeys.isNotEmpty()) {
            holder.send(HomeEffect.ShareContacts(lookupKeys))
        }
        clear()
    }

    private fun onDeleteClick() {
        val selectedKeys = selectedKeys()
        if (selectedKeys.isEmpty()) return
        val contactIds = contacts
            .filter { it.key in selectedKeys }
            .mapNotNull { (it.key as? ContactItemKey.Local)?.id }
        if (contactIds.isEmpty()) {
            clear()
            return
        }
        // The selection is kept until DeletionFinished is received
        holder.send(HomeEffect.DeleteContacts(contactIds))
    }

    private fun onLinkClick() {
        val contactIds = selectedKeys()
            .filterIsInstance<ContactItemKey.Local>()
            .map { it.id }
        if (contactIds.size >= MIN_CONTACTS_TO_LINK) {
            holder.send(HomeEffect.LinkContacts(contactIds))
        }
        clear()
    }

    private fun selectedKeys(): Set<ContactItemKey> {
        return holder.state.value.selectedKeys intersect contacts.mapTo(mutableSetOf()) { it.key }
    }

    private companion object {
        const val MIN_CONTACTS_TO_LINK = 2
    }
}
