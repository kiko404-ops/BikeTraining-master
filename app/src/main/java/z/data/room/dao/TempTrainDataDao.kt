package z.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import z.data.room.entity.TempTrainData

/**
 * 临时训练数据DAO
 */
@Dao
interface TempTrainDataDao {

    /**
     * 插入或更新临时训练数据
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(tempData: TempTrainData): Long

    /**
     * 获取最新的临时训练数据
     */
    @Query("SELECT * FROM temp_train_data WHERE phone = :phone ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestTempData(phone: String): TempTrainData?

    /**
     * 获取所有临时训练数据
     */
    @Query("SELECT * FROM temp_train_data WHERE phone = :phone ORDER BY timestamp DESC")
    suspend fun getAllTempData(phone: String): List<TempTrainData>

    /**
     * 删除指定临时数据
     */
    @Query("DELETE FROM temp_train_data WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    /**
     * 删除所有临时数据
     */
    @Query("DELETE FROM temp_train_data WHERE phone = :phone")
    suspend fun deleteAllByPhone(phone: String): Int

    /**
     * 清理过期的临时数据（超过24小时）
     */
    @Query("DELETE FROM temp_train_data WHERE timestamp < :expireTime")
    suspend fun deleteExpiredData(expireTime: Long): Int
}
