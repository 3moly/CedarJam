package com.moly3.cedarjam.core.domain.model.request

import com.moly3.cedarjam.core.domain.model.RowId

data class EditRowCollection(
    val rowId: RowId,
    val editRowFields: EditRowFields,
    val modifiedTime: Long
)

data class EditRowFields(
    val name: String? = null,
    val translation:  String? = null,
    val pronunciation:  String? = null,
    val exampleSentence: String? = null,
    val fileRelativePath: String? = null,
    val imgRelativePath:  String? = null,
    val webLink:  String? = null,
    val points: Long? = null,
)