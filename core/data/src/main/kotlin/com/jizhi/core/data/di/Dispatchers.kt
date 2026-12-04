package com.jizhi.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier

/**
 * IO 调度器限定符
 *
 * 把 `Dispatchers.IO` 从代码里硬编码改成依赖注入。
 *
 * 硬编码时，依赖 IO 的单元测试无法控制时序 —— 测试要么真的跑在 IO 线程上
 * （不确定、可能挂起），要么只能避开被测逻辑。注入之后，测试可以用
 * `StandardTestDispatcher` 替换掉 IO 调度器，让整个调用链同步可测。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/**
 * 调度器绑定
 */
@Module
@InstallIn(SingletonComponent::class)
object DispatchersModule {

    /**
     * IO 调度器
     *
     * 用于数据库、网络、DataStore 等阻塞式操作。
     */
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
