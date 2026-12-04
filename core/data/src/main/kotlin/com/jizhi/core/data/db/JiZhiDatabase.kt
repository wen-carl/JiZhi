package com.jizhi.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * 今日诗词数据库类
 * 管理句子数据的本地存储
 */
@Database(
    entities = [SentenceEntity::class],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class JiZhiDatabase : RoomDatabase() {

    /**
     * 获取句子数据访问对象
     */
    abstract fun sentenceDao(): SentenceDao

    companion object {
        private const val DATABASE_NAME = "jizhi_database.db"

        @Volatile
        private var INSTANCE: JiZhiDatabase? = null

        /**
         * 获取数据库单例实例
         */
        fun getInstance(context: Context): JiZhiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    JiZhiDatabase::class.java,
                    DATABASE_NAME
                )
                    // 显式迁移，不用破坏式重建。
                    // v0.0.1 发布的是 schema v1（列表字段以 ||| 分隔存储、
                    // 多一列 isFromWidget），迁移到 v2 时必须保住用户的
                    // 收藏标记与历史记录 —— 这两样无法从网络重新获取。
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
