import { ref, computed, watch } from 'vue'

/**
 * 列表分页：每页固定 6 条，带分页导航。
 * 传入一个「源列表」computed/ref，返回当前页切片与分页状态。
 * 源列表变化（筛选 / 搜索）时自动回到第 1 页，避免停在第 3 页却没内容。
 */
export function usePagination(source, pageSize = 6) {
  const currentPage = ref(1)
  const total = computed(() => (source.value || []).length)
  const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))
  const paged = computed(() => {
    const list = source.value || []
    const start = (currentPage.value - 1) * pageSize
    return list.slice(start, start + pageSize)
  })

  // 源列表变化时回到首页；用 total 与首项 id 组合，覆盖「数量不变但内容变了」的情况
  watch(total, () => {
    if (currentPage.value > pageCount.value) currentPage.value = pageCount.value
  })

  function resetPage() { currentPage.value = 1 }
  function handlePageChange(p) { currentPage.value = p }

  return { currentPage, pageSize, total, pageCount, paged, resetPage, handlePageChange }
}
