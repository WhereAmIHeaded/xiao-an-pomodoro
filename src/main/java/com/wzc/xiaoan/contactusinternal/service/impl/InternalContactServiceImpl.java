package com.wzc.xiaoan.contactusinternal.service.impl;

import com.wzc.xiaoan.contactusinternal.dto.InternalContactRequestDto;
import com.wzc.xiaoan.contactusinternal.entity.InternalContactMessage;
import com.wzc.xiaoan.contactusinternal.repository.InternalContactMessageRepository;
import com.wzc.xiaoan.contactusinternal.service.IInternalContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InternalContactServiceImpl implements IInternalContactService {

    private final InternalContactMessageRepository contactMessageRepository;

    @Override
    public boolean saveInternalContactMessage(InternalContactRequestDto contactRequest) {
        InternalContactMessage savedMessage = contactMessageRepository.save(transformToEntity(contactRequest));
        return savedMessage.getId() != null;
    }

    private InternalContactMessage transformToEntity(InternalContactRequestDto contactRequest) {
        InternalContactMessage contactMessage = new InternalContactMessage();
        contactMessage.setName(contactRequest.name());
        contactMessage.setEmail(contactRequest.email());
        contactMessage.setSubject(contactRequest.subject());
        contactMessage.setMessage(contactRequest.message());
        contactMessage.setPosition(contactRequest.position());
        contactMessage.setStatus("New");
        return contactMessage;
    }
}
