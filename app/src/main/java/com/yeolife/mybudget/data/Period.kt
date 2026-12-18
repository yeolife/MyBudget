package com.yeolife.mybudget.data

import java.util.Calendar

/*
 * 정산 기간. 시작일이 20일이면 "12월"은 11/20 ~ 12/19.
 * 시작일이 1일이면 달력의 한 달과 같다.
 */

/** 월급날 기준 기본 시작일 */
const val DEFAULT_START_DAY = 20

/** 모든 달에 있는 날짜만 시작일로 쓸 수 있다 */
const val MAX_START_DAY = 28

data class Day(val year: Int, val month: Int, val day: Int) : Comparable<Day> {
    override fun compareTo(other: Day) = compareValuesBy(this, other, Day::year, Day::month, Day::day)

    companion object {
        fun today(): Day = Calendar.getInstance().run {
            Day(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))
        }
    }
}

/** 그 날이 속한 정산 월 */
fun AppData.periodOf(d: Day): YearMonth {
    val ym = YearMonth(d.year, d.month)
    return if (startDay > 1 && d.day >= startDay) ym.plusMonths(1) else ym
}

fun AppData.currentPeriod(): YearMonth = periodOf(Day.today())

/** "매월 day일"이 정산 월 ym 에서 실제로 며칠인지 (없는 날짜는 말일) */
fun AppData.dateIn(ym: YearMonth, day: Int): Day {
    val m = if (startDay > 1 && day >= startDay) ym.plusMonths(-1) else ym
    return Day(m.year, m.month, day.coerceAtMost(m.lengthOfMonth))
}

fun AppData.periodStart(ym: YearMonth): Day = dateIn(ym, startDay)

fun AppData.periodEnd(ym: YearMonth): Day =
    if (startDay > 1) Day(ym.year, ym.month, startDay - 1) else Day(ym.year, ym.month, ym.lengthOfMonth)

fun AppData.withStartDay(day: Int) = copy(startDay = day.coerceIn(1, MAX_START_DAY))
