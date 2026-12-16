package com.grin.contactmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ContactDao {
    @Query("SELECT * FROM contacts WHERE ownerId = :ownerId")
    abstract fun observe(ownerId: String): Flow<List<ContactEntity>>

    @Query("DELETE FROM contacts")
    abstract suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<ContactEntity>)

    @Transaction
    open suspend fun replaceAll(items: List<ContactEntity>) {
        clear()
        insertAll(items)
    }
}
