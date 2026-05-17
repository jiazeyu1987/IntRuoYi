function findActiveRange(counts, minCount) {
  const active = counts
    .map((count, index) => ({ count, index }))
    .filter((item) => item.count > minCount)
    .map((item) => item.index)
  if (active.length === 0) {
    return null
  }
  return { start: active[0], end: active[active.length - 1] }
}

function findTopBoundary(rowCounts, denseMinCount, activeMinCount) {
  const dense = rowCounts
    .map((count, index) => ({ count, index }))
    .filter((item) => item.count > denseMinCount)
    .map((item) => item.index)
  if (dense.length > 0) {
    return dense[0]
  }
  const active = findActiveRange(rowCounts, activeMinCount)
  return active ? active.start : null
}

function computeCanvasCropBounds({
  columnCounts,
  rowCounts,
  columnMinCount = 80,
  rowMinCount = 80,
  denseRowMinCount = 500,
  padding = { left: 0, right: 8, top: 0, bottom: 24 }
}) {
  const columnRange = findActiveRange(columnCounts, columnMinCount)
  const rowRange = findActiveRange(rowCounts, rowMinCount)
  if (!columnRange || !rowRange) {
    throw new Error('missing_active_report_surface')
  }
  const top = findTopBoundary(rowCounts, denseRowMinCount, rowMinCount)
  if (top === null) {
    throw new Error('missing_active_report_top')
  }
  return {
    left: Math.max(0, columnRange.start - padding.left),
    right: columnRange.end + padding.right,
    top: Math.max(0, top - padding.top),
    bottom: rowRange.end + padding.bottom
  }
}

module.exports = {
  computeCanvasCropBounds,
  findActiveRange,
  findTopBoundary
}
