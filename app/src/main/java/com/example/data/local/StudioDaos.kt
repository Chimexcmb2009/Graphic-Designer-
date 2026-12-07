package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DesignProjectDao {
    @Query("SELECT * FROM design_projects ORDER BY updatedAtMillis DESC")
    fun observeAllProjects(): Flow<List<DesignProjectEntity>>

    @Query("SELECT * FROM design_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): DesignProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: DesignProjectEntity)

    @Query("DELETE FROM design_projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)
}

@Dao
interface CutoutDao {
    @Query("SELECT * FROM saved_cutouts ORDER BY createdAtMillis DESC")
    fun observeAllCutouts(): Flow<List<CutoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCutout(cutout: CutoutEntity)

    @Query("DELETE FROM saved_cutouts WHERE id = :id")
    suspend fun deleteCutoutById(id: String)
}
