package com.wzc.xiaoan.contactusinternal.service;

import com.wzc.xiaoan.contactusinternal.dto.InternalContactRequestDto;

public interface IInternalContactService {

    boolean saveInternalContactMessage(InternalContactRequestDto contactRequest);
}
