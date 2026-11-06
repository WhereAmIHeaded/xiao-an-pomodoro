package com.wzc.xiaoan.contactus.service;

import com.wzc.xiaoan.contactus.dto.ContactRequestDto;

public interface IContactService {

    boolean saveContactMessage(ContactRequestDto contactRequest);
}
