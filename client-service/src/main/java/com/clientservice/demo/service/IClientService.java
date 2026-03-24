package com.clientservice.demo.service;

import com.clientservice.demo.entity.Client;

import java.util.List;

public interface IClientService {

    Client createClient(Client client);

    List<Client> getAllClients();

    Client getClientById(Long id);

    void deleteClient(Long id);
}
