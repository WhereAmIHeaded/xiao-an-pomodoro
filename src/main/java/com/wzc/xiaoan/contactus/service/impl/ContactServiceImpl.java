package com.wzc.xiaoan.contactus.service.impl;

import com.wzc.xiaoan.contactus.dto.ContactRequestDto;
import com.wzc.xiaoan.contactus.entity.ContactMessage;
import com.wzc.xiaoan.contactus.repository.ContactMessageRepository;
import com.wzc.xiaoan.contactus.service.IContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ContactServiceImpl implements IContactService {

    private final ContactMessageRepository contactMessageRepository;

    @Override
    public boolean saveContactMessage(ContactRequestDto contactRequest) {
        ContactMessage savedMessage = contactMessageRepository.save(transformToEntity(contactRequest));
        return savedMessage.getId() != null;
    }

    private ContactMessage transformToEntity(ContactRequestDto contactRequest) {
        ContactMessage contactMessage = new ContactMessage();
        BeanUtils.copyProperties(contactRequest, contactMessage);
        contactMessage.setStatus("New");
        return contactMessage;
    }
}
