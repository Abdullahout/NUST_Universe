package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CafeDao {
    @Query("SELECT * FROM cafes ORDER BY shortCode ASC, name ASC")
    fun observeAllCafes(): Flow<List<CafeEntity>>

    @Query("SELECT * FROM cafes WHERE id = :cafeId LIMIT 1")
    fun observeCafeById(cafeId: String): Flow<CafeEntity?>

    @Query("SELECT * FROM menu_items ORDER BY category ASC, itemName ASC")
    fun observeAllMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT * FROM menu_items WHERE cafeId = :cafeId ORDER BY category ASC, itemName ASC")
    fun observeMenuItemsForCafe(cafeId: String): Flow<List<MenuItemEntity>>

    @Query("SELECT COUNT(*) FROM cafes")
    suspend fun getCafeCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCafes(cafes: List<CafeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCafe(cafe: CafeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItems(items: List<MenuItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItem(item: MenuItemEntity)

    @Query("DELETE FROM cafes")
    suspend fun deleteAllCafes()

    @Query(
        """
        UPDATE cafes SET
            overallRating = :overallRating,
            tasteScore = :tasteScore,
            hygieneScore = :hygieneScore,
            valueScore = :valueScore,
            verifiedBy = :verifiedBy,
            lastVerifiedDate = :lastVerifiedDate,
            reviewSummary = :reviewSummary
        WHERE id = :cafeId
        """
    )
    suspend fun updateVerifiedReview(
        cafeId: String,
        overallRating: Double,
        tasteScore: Double,
        hygieneScore: Double,
        valueScore: Double,
        verifiedBy: String,
        lastVerifiedDate: String,
        reviewSummary: String
    )
}

@Dao
interface ClubDao {
    @Query("SELECT * FROM clubs WHERE isActive = 1 ORDER BY name ASC")
    fun observeActiveClubs(): Flow<List<ClubEntity>>

    @Query("SELECT * FROM clubs WHERE id = :clubId LIMIT 1")
    fun observeClubById(clubId: String): Flow<ClubEntity?>

    @Query("SELECT * FROM announcements ORDER BY isPinned DESC, publishedAt DESC")
    fun observeAllAnnouncements(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements WHERE clubId = :clubId ORDER BY isPinned DESC, publishedAt DESC")
    fun observeAnnouncementsForClub(clubId: String): Flow<List<AnnouncementEntity>>

    @Query("SELECT COUNT(*) FROM clubs")
    suspend fun getClubCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClubs(clubs: List<ClubEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncements(announcements: List<AnnouncementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncement(announcement: AnnouncementEntity)

    @Query("DELETE FROM announcements WHERE id = :announcementId")
    suspend fun deleteAnnouncementById(announcementId: String)

    @Query("DELETE FROM clubs")
    suspend fun deleteAllClubs()
}

@Dao
interface MarcaDao {
    @Query("SELECT * FROM marcas ORDER BY name ASC")
    fun observeAllMarcas(): Flow<List<MarcaEntity>>

    @Query("SELECT * FROM marcas WHERE id = :marcaId LIMIT 1")
    fun observeMarcaById(marcaId: String): Flow<MarcaEntity?>

    @Query("SELECT COUNT(*) FROM marcas")
    suspend fun getMarcaCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarcas(marcas: List<MarcaEntity>)

    @Query("DELETE FROM marcas")
    suspend fun deleteAllMarcas()
}

@Dao
interface DepartmentDao {
    @Query("SELECT * FROM departments ORDER BY shortCode ASC, name ASC")
    fun observeAllDepartments(): Flow<List<DepartmentEntity>>

    @Query("SELECT COUNT(*) FROM departments")
    suspend fun getDepartmentCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDepartments(departments: List<DepartmentEntity>)

    @Query("DELETE FROM departments")
    suspend fun deleteAllDepartments()
}

