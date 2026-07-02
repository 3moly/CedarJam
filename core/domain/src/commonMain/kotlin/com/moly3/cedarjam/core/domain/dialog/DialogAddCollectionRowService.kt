package com.moly3.cedarjam.core.domain.dialog

import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.service.WorkspaceSession

class DialogAddCollectionRowService(register: IDialogRegister) :
    GlobalDialog<WorkspaceSession, CollectionRowDTO?>(closeValue = null, register = register)