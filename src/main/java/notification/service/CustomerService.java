package com.mentorship.notification_service.service;

import com.mentorship.notification_service.model.CustomerInfo;
import com.mentorship.notification_service.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    public CustomerService(CustomerRepository customerRepository){
        this.customerRepository = customerRepository;
    }

    public Map<String, CustomerInfo> getCustomerInfo( Collection<String> transactionIds) {

        return customerRepository.findByUserIds(transactionIds);
    }
}
