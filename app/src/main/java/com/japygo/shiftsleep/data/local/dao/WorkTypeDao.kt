package com.japygo.shiftsleep.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkTypeDao {
    @Query("SELECT * FROM work_types")
    fun getAllWorkTypes(): Flow<List<WorkTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkType(workType: WorkTypeEntity)

    @Delete
    suspend fun deleteWorkType(workType: WorkTypeEntity)

    @Query("SELECT * FROM work_types WHERE id = :id")
    suspend fun getWorkTypeById(id: Long): WorkTypeEntity?
}
