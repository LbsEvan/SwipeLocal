package com.leonxlnx.imagesorter.data

/** Require a known source size before putting the original in the trash queue. */
internal fun completeCopy(source: Long?, written: Long, destination: Long?): Boolean =
    written > 0 && source == written && destination == written
