package z.data.room.dao

import androidx.room.*
import z.data.room.entity.TrainData


@Dao
interface TrainDataDao{
    @Insert
    fun insert(bean: TrainData)

    @Query("SELECT * FROM TrainData WHERE phone = :phone")
    fun query(phone: String): List<TrainData>

    @Update
    fun update(bean: TrainData)

    @Query("SELECT * FROM TrainData")
    fun queryAll(): List<TrainData>


    @Delete
    fun delete(bean: TrainData)
}