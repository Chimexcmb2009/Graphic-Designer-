package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "design_projects")
data class DesignProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val canvasWidthPx: Int,
    val canvasHeightPx: Int,
    val documentJson: String,
    val thumbnailPath: String?,
    val updatedAtMillis: Long
)

@Entity(tableName = "saved_cutouts")
data class CutoutEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val widthPx: Int,
    val heightPx: Int,
    val createdAtMillis: Long
)
