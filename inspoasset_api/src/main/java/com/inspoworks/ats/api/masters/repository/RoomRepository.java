package com.inspoworks.ats.api.masters.repository;


import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.DisposalMethod;
import com.inspoworks.ats.api.masters.model.Room;
import java.util.Optional;

@Repository
public interface RoomRepository extends BaseRepository<Room, String>{
	
	@Query(value="Select * from tbl_room", nativeQuery = true)
	List<Room> findByAll();

	List<Room> findByBuildingId(String building);
	
	List<Room> findByBuildingIdIn(List<String> buildings);
	List<Room> findByBuildingIdInAndStatusIgnoreCase(List<String> buildings, String status);

	@Query("SELECT r FROM Room r WHERE LOWER(TRIM(r.roomName)) = LOWER(TRIM(:roomName))")
	List<Room> findByRoomName(@Param("roomName")String roomName);
	
	@Query(value="Select r.* as room from tbl_room r WHERE r.room_id = ?1 and r.building_id=?2 ", nativeQuery = true)
	List<Room> findRoomIdAndByBuildingId(String roomId,String buildingId);
	
	@Query(value="Select r.* as room from tbl_room r WHERE r.room_id = ?1 ", nativeQuery = true)
	List<Room> findByRoomId(String roomId);

	@Query("SELECT r FROM Room r WHERE LOWER(TRIM(r.roomName)) = LOWER(TRIM(:roomName)) AND r.buildingId = :buildingId")
    List<Room> findByRoomNameIgnoreCaseAndBuildingId(@Param("roomName")String roomName,@Param("buildingId") String buildingId);

	@Query("SELECT d FROM Room d " +
       "WHERE d.status != 'DELETE' AND (" +
       ":search IS NULL OR (" +
       "LOWER(d.roomName) LIKE CONCAT('%', :search, '%') OR " +
       "LOWER(d.buildingId) LIKE CONCAT('%', :search, '%') OR " +
       "LOWER(d.roomId) LIKE CONCAT('%', :search, '%')" +
       ")) " +
       "ORDER BY COALESCE(d.modifiedOn, d.createdOn) DESC")
Page<Room> search(
        @Param("search") String search,
        Pageable pageable
);

	List<Room> findByRoomNameIgnoreCase(String roomName);
boolean existsByRoomNameIgnoreCaseAndRoomIdNot(String roomName, String roomId);	

@Query("SELECT r.roomId FROM Room r WHERE r.roomId LIKE 'RM%'")
List<String> findAllRoomIds();

boolean existsByRoomId(String roomId);

@Query("SELECT r FROM Room r WHERE r.roomId = :roomId AND r.status = :status")
Optional<Room> findByRoomIdAndStatus(@Param("roomId") String roomId, @Param("status") String status);

List<Room> findByStatusIgnoreCase(String status);

}
