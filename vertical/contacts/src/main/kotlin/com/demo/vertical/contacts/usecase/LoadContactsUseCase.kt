package com.demo.vertical.contacts.usecase

import com.demo.lib.storage.ContactItem
import com.demo.lib.storage.impl.dao.ContactDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LoadContactsUseCase(private val contactDao: ContactDao) {

    fun observe(): Flow<List<ContactItem>> = contactDao.observeAll().map { entities ->
        entities.map { entity ->
            ContactItem(
                id = entity.id,
                name = entity.name,
                email = entity.email,
                phone = entity.phone,
            )
        }
    }
}
