package com.daniel.repositories;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServerRepository extends JpaRepository<Server, Long> {
	Optional<Server> findByName(String name);

	List<Server> findByStatus(ServerStatus status);
}
