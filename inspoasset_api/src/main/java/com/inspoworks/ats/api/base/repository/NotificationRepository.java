package com.inspoworks.ats.api.base.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.model.Notification;

@Repository
public interface NotificationRepository extends  BaseRepository<Notification, Long> {
	 
	public List<Notification> findByUserId(String userId);

 	public List<Notification> findByAssetId(String assetId);

	List<Notification> findByTransactionIdIn(List<String> transactionIds);

	List<Notification> findBySubjectIn(List<String> subjects);

	List<Notification> findBySubjectInAndIsRead(List<String> subjects, boolean isRead);


	void deleteByWarrantyId(String warrantyId);
 	@Query("SELECT n FROM Notification n WHERE  n.userId =:createdBy  AND n.isRead = :isRead")
 	public List<Notification> findByUserIdAndRead(@Param("createdBy") String userId,@Param("isRead") boolean read);

 	@Query("SELECT n FROM Notification n WHERE n.inspectionId = :inspectionId  AND n.title = :string")
	public List<Notification> findByInspectionIdAndType(@Param("inspectionId")String inspectionId,@Param("string") String string);

	@Query("SELECT n FROM Notification n WHERE n.inspectionId = :inspectionId  AND n.title = :string AND n.createdOn BETWEEN :startDate AND :endDate")
	public List<Notification> findByInspectionIdAndTypeAndCreatedOn(@Param("inspectionId")String inspectionId,@Param("string") String string,@Param("startDate") Date startdate,@Param("endDate") Date enddate);

	@Query("SELECT n FROM Notification n WHERE n.inspectionId = :inspectionId  AND n.title = :string ")
	public List<Notification> findByInspectionStatus(@Param("inspectionId")String inspectionId,@Param("string") String string);

}
