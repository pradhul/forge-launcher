package com.sduduzog.slimlauncher.data

import androidx.lifecycle.LiveData
import androidx.room.*
import com.sduduzog.slimlauncher.models.HomeApp

@Dao
interface BaseDao {

    @get:Query("SELECT * FROM home_apps ORDER BY sorting_index ASC")
    val apps: LiveData<List<HomeApp>>

    @Query("SELECT * FROM home_apps ORDER BY sorting_index ASC")
    fun getAppsSync(): List<HomeApp>

    @Query("SELECT COUNT(*) FROM home_apps")
    fun countApps(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun add(app: HomeApp)

    @Update(onConflict = OnConflictStrategy.REPLACE)
    fun update(vararg apps: HomeApp)

    /**
     * sorting_index is a home grid cell (v41+). Removing an icon leaves its
     * cell empty; the other icons stay where the user put them.
     */
    @Transaction
    fun remove(app: HomeApp){
        removeFromTable(app)
    }

    @Delete
    fun removeFromTable(app: HomeApp)

    @Query("UPDATE home_apps SET sorting_index = sorting_index - 1 WHERE sorting_index > :sortingIndex")
    fun updateIndices(sortingIndex : Int)

    @Query("DELETE FROM home_apps")
    fun clearTable()
}