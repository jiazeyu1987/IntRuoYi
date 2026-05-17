const assert = require('node:assert/strict')
const { computeCanvasCropBounds } = require('./report-screenshot-bounds.cjs')

function testComputeCanvasCropBoundsUsesDenseTopBoundary() {
  const columnCounts = new Array(1200).fill(0)
  const rowCounts = new Array(2200).fill(0)
  for (let index = 0; index <= 981; index++) {
    columnCounts[index] = 120
  }
  for (let index = 14; index <= 2097; index++) {
    rowCounts[index] = 120
  }
  rowCounts[40] = 980
  rowCounts[111] = 980
  const bounds = computeCanvasCropBounds({ columnCounts, rowCounts })
  assert.deepEqual(bounds, {
    left: 0,
    right: 989,
    top: 40,
    bottom: 2121
  })
}

function testComputeCanvasCropBoundsFallsBackToActiveTopWhenNoDenseRow() {
  const columnCounts = new Array(400).fill(0)
  const rowCounts = new Array(500).fill(0)
  for (let index = 10; index <= 210; index++) {
    columnCounts[index] = 90
  }
  for (let index = 55; index <= 330; index++) {
    rowCounts[index] = 120
  }
  const bounds = computeCanvasCropBounds({
    columnCounts,
    rowCounts,
    denseRowMinCount: 500
  })
  assert.deepEqual(bounds, {
    left: 10,
    right: 218,
    top: 55,
    bottom: 354
  })
}

function main() {
  testComputeCanvasCropBoundsUsesDenseTopBoundary()
  testComputeCanvasCropBoundsFallsBackToActiveTopWhenNoDenseRow()
  console.log('report-screenshot-bounds tests passed')
}

main()
