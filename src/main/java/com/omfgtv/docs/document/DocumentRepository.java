package com.omfgtv.docs.document;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

	@Query("""
			select d from Document d
			where d.user.id = :userId
			  and (:q is null or :q = '' or lower(d.title) like lower(concat('%', :q, '%')))
			""")
	Page<Document> search(@Param("userId") UUID userId, @Param("q") String q, Pageable pageable);

	@EntityGraph(attributePaths = "files")
	Optional<Document> findWithFilesByIdAndUser_Id(UUID id, UUID userId);

	@EntityGraph(attributePaths = "files")
	@Query("select d from Document d where d.id in :ids and d.user.id = :userId")
	List<Document> findWithFilesByIdInAndUser_Id(@Param("ids") Collection<UUID> ids, @Param("userId") UUID userId);
}
