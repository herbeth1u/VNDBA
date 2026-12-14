package org.vndba.feature.vnlist

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.vndba.data.vnlist.SampleLabelEntity
import org.vndba.data.vnlist.SampleVnEntity
import org.vndba.data.vnlist.SampleVnLabelEntity
import org.vndba.data.vnlist.VnListDao
import org.vndba.data.vnlist.VnListDataSource
import org.vndba.data.vnlist.VnListRepository

/** TEST-3: `Dispatchers.setMain(UnconfinedTestDispatcher())`, collection in `backgroundScope`, assertion on `.value`. */
@OptIn(ExperimentalCoroutinesApi::class)
class VnListViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun sortsTheTitlesAndTogglesTheDirection() =
        runTest(UnconfinedTestDispatcher()) {
            val dao = FakeVnListDao(listOf("b", "a", "c"))
            val viewModel = VnListViewModel(VnListKey("Heading"), VnListRepository(VnListDataSource(dao)))
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(VnListUiState("Heading", persistentListOf("a", "b", "c"), false), viewModel.uiState.value)

            viewModel.onToggleSort()
            assertEquals(VnListUiState("Heading", persistentListOf("c", "b", "a"), true), viewModel.uiState.value)
        }
}

/** A fake, not a mock (QUAL-8). */
private class FakeVnListDao(
    titles: List<String>,
) : VnListDao {
    private val vns = MutableStateFlow(titles.map { SampleVnEntity(id = it, title = it) })

    override fun observeVns(): Flow<List<SampleVnEntity>> = vns

    override suspend fun insertVns(vns: List<SampleVnEntity>) = Unit

    override suspend fun insertLabels(labels: List<SampleLabelEntity>) = Unit

    override suspend fun insertLinks(links: List<SampleVnLabelEntity>) = Unit

    override suspend fun vnsWithLabel(labelId: Int): List<SampleVnEntity> = emptyList()
}
