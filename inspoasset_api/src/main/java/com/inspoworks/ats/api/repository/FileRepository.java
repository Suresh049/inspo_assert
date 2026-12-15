package com.inspoworks.ats.api.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.model.File;

@Repository
public interface FileRepository extends BaseRepository<File, String> {
	
	public List<File> findByMappingId(String mappingId);
	File findByFileId(String fileId);
	
}
