package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cafes")
data class CafeEntity(
    @PrimaryKey val id: String,
    val shortCode: String,
    val name: String,
    val zone: String,
    val openHours: String,
    val priceTier: String,
    val overallRating: Double,
    val tasteScore: Double,
    val hygieneScore: Double,
    val valueScore: Double,
    val verifiedBy: String,
    val lastVerifiedDate: String,
    val reviewSummary: String,
    val bannerImageKey: String
)

@Entity(
    tableName = "menu_items",
    foreignKeys = [
        ForeignKey(
            entity = CafeEntity::class,
            parentColumns = ["id"],
            childColumns = ["cafeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cafeId")]
)
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val cafeId: String,
    val category: String,
    val itemName: String,
    val pricePkr: Int,
    val isAvailable: Boolean,
    val testerNote: String
)

@Entity(tableName = "clubs")
data class ClubEntity(
    @PrimaryKey val id: String,
    val acronym: String,
    val name: String,
    val category: String,
    val description: String,
    val schoolOrOffice: String,
    val isActive: Boolean,
    val contactEmail: String
)

@Entity(
    tableName = "announcements",
    foreignKeys = [
        ForeignKey(
            entity = ClubEntity::class,
            parentColumns = ["id"],
            childColumns = ["clubId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clubId")]
)
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val clubId: String,
    val title: String,
    val body: String,
    val publishedAt: String,
    val eventDate: String,
    val venue: String,
    val isPinned: Boolean,
    val actionUrl: String?
)

@Entity(tableName = "marcas")
data class MarcaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val zone: String,
    val summary: String,
    val bestTimeToVisit: String,
    val latitude: Double,
    val longitude: Double,
    val primaryImageKey: String,
    val galleryImageKeysCsv: String
)

@Entity(tableName = "departments")
data class DepartmentEntity(
    @PrimaryKey val id: String,
    val shortCode: String,
    val name: String,
    val heroBadge: String,
    val heroTitle: String,
    val bannerImageKey: String,
    val statsJson: String,
    val storyTitle: String,
    val storySubtitle: String,
    val sectionsJson: String
)

