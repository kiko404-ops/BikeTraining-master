package z.data.room.dao

import androidx.room.*
import z.data.room.entity.FileUrlInfo

@Dao
interface FileUrlInfoDao{
    @Insert
    fun insert(bean: FileUrlInfo)

    @Query("SELECT * FROM FileUrlInfo WHERE localFile = :localFile")
    fun query(localFile: String): List<FileUrlInfo>

    @Update
    fun update(bean: FileUrlInfo)

    @Query("SELECT * FROM FileUrlInfo WHERE updated = 0")
    fun queryAllUpdate(): List<FileUrlInfo>
}