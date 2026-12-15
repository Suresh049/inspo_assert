package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.Building;
import com.inspoworks.ats.api.masters.model.Room;
import com.inspoworks.ats.api.masters.repository.BuildingRepository;
import com.inspoworks.ats.api.masters.repository.RoomRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class RoomService implements BaseService<Room, String> {

	private Logger logger = LogManager.getLogger(RoomService.class);

	@Autowired(required = true)
	private RoomRepository repository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private BuildingRepository buildingRepository;

	@Autowired
    private AssetRepository assetRepository;


	@Override
	public List<Room> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<Room> rooms = repository.findByStatusIgnoreCase("active");
				if(!rooms.isEmpty()) {
					enrichWithBuildingName(rooms);
					return rooms.stream().sorted(Comparator.comparing(Room::getCreatedOn,Comparator.reverseOrder())).collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("", e);
			return new ArrayList<Room>();
		}
		return new ArrayList<>();
	}

	@Override
	public Room findById(String id) {
		try {
			Optional<Room> option = repository.findById(id);
			if (option.isPresent()) {
				Room room = option.get();
                enrichWithBuildingName(List.of(room));
				return option.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}
	
	public List<Room> findByBuildingIds(List<String> buildingId) {
		try {
			List<Room> rooms = repository.findByBuildingIdInAndStatusIgnoreCase(buildingId, "active");
   			return !rooms.isEmpty() ? rooms : new ArrayList<Room>(); 
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}
	
	public List<Room> findRoomIdAndByBuildingId(String roomId,String buildingId) {
		try {
			List<Room> rooms =null;
			if(null!=roomId) {
				rooms = repository.findByRoomId(roomId);
			}
			else if(null!=buildingId) {
				rooms = repository.findByBuildingId(buildingId);
			}else {
			 rooms = repository.findByAll();
			}
   			return !rooms.isEmpty() ? rooms : new ArrayList<>(); 
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<Room> create(Room t) {
		Result<Room> result = new Result<>();
		try {
			 User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            result.setCode("1111");
            result.setMessage("Unauthorized user");
            return result;
        }

        // List<Room> list = repository.findByRoomNameIgnoreCaseAndBuildingId(
        //         t.getRoomName().trim(), t.getBuildingId()
        // );
        // if (!list.isEmpty()) {
        //     result.setCode("1111");
        //     result.setMessage("Room name already exists in this building");
        //     return result;
        // }
	
				List<Room> existing = repository.findByRoomNameIgnoreCase(
						t.getRoomName().trim()
				);

				if (!existing.isEmpty()) {
					boolean hasActiveRecord = existing.stream()
							.anyMatch(r -> r.getStatus() != null &&
										!r.getStatus().trim().equalsIgnoreCase("DELETE"));

					if (hasActiveRecord) {
						result.setCode("1111");
						result.setMessage("Room name already exists");
						return result;
					}
				
				}

        List<String> allRoomIds = repository.findAllRoomIds();
        long maxSeq = allRoomIds.stream()
                .filter(id -> id.matches("^RM\\d{3}$"))  // Only RM + exactly 3 digits
                .mapToLong(id -> Long.parseLong(id.substring(2)))
                .max()
                .orElse(0L);

        long nextSeq = maxSeq + 1;
        String newRoomId;
        do {
            newRoomId = CommonUtil.getID("RM", nextSeq);
            nextSeq++;
        } while (repository.existsByRoomId(newRoomId));

        t.setRoomId(newRoomId);
		t.setStatus("Active");
        CommonUtil.setCreatedOn(t);
        Room r = repository.save(t);
        enrichWithBuildingName(List.of(r));

        result.setCode("0000");
        result.setMessage("Successfully Created");
        result.setData(r);
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage(e.getMessage());
			logger.error("", e);
		}
		return result;
	}

@Override
public Result<Room> update(Room t) {
    Result<Room> result = new Result<>();
    try {
        if (t.getRoomId() == null) {
            result.setCode("1111");
            result.setMessage("Room ID is required");
            return result;
        }

        Optional<Room> existing = repository.findById(t.getRoomId());

        if (existing.isPresent()) {
            Room existingRoom = existing.get();

          
            boolean nameChanged = !existingRoom.getRoomName()
                                    .trim()
                                    .equalsIgnoreCase(t.getRoomName().trim());

            if (nameChanged) {
                boolean isDuplicate = repository
                    .findByRoomNameIgnoreCase(t.getRoomName().trim())
                    .stream()
                    .anyMatch(r -> !r.getRoomId().toString()
                                    .equals(t.getRoomId().toString()));

                if (isDuplicate) {
                    result.setCode("1111");
                    result.setMessage("Room name already exists");
                    return result;
                }
            }

            existingRoom.setRoomName(t.getRoomName().trim());
            existingRoom.setBuildingId(t.getBuildingId());
            CommonUtil.setModifiedOn(existingRoom);

            Room saved = repository.save(existingRoom);
            enrichWithBuildingName(List.of(saved));

            result.setCode("0000");
            result.setMessage("Successfully Updated");
            result.setData(saved);

        } else {
            result.setCode("1111");
            result.setMessage("Room not found");
        }

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("", e);
    }
    return result;
}
@Override
public Result<Room> delete(String id) {
    Result<Room> result = new Result<>();
    try {
       
        // Optional<Room> dr = repository.findById(id);
        // if (!dr.isPresent()) {
        //     result.setCode("1111");
        //     result.setMessage("Room not found");
        //     return result;
        // }
        Room room = repository.findByRoomIdAndStatus(id, "Active")
                .orElse(null);

        if (room == null) {
            result.setCode("1111");
            result.setMessage("Room not found or already inactive.");
            return result;
        }
    
        List<Asset> linkedAssets = assetRepository.findByRoom(id);
        if (!linkedAssets.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedAssets.size() + " asset(s) are linked to this room.");
            return result;
        }


        room.setStatus("DELETE");
        repository.save(room);

        result.setCode("0000");
        result.setMessage(id + " marked as DELETE successfully.");

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("", e);
    }
    return result;
}
	public List<Room> findByBuildingId(String building) {
		try {
			List<Room> dr = repository.findByBuildingId(building);
//			mongoOperations.find(new Query(Criteria.where("buildingId").is(building)), Room.class);
			if(!dr.isEmpty()) {
				enrichWithBuildingName(dr);
				return dr;
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}
	
	
	public void updateKey(Map<String, BiConsumer<Room, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("buidling", (Room, cell) -> Room.setBuildingName(cell.getStringCellValue()));
		columnPropertyMapping.put("room", (Room, cell) -> Room.setRoomName(cell.getStringCellValue())); 
 	}
	

	public List<Room> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = userRepository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<Room> rooms = new ArrayList<Room>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<Room, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    Room Room = new Room();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(Room, cell);
				        Room.setCreatedOn(new Date());
				      }
			    }
 			   rooms.add(Room); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(rooms)) {
				rooms.forEach(Room->{
					Room.setRoomId("R0000" + repository.count()+1);
					
 					repository.save(Room);
				});	
			} 
			 return rooms;
		}
		return new ArrayList<Room>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	

	private void enrichWithBuildingName(List<Room> rooms) {
   
    List<String> buildingIds = rooms.stream()
        .map(Room::getBuildingId)
        .filter(id -> id != null)
        .distinct()
        .collect(Collectors.toList());

    
    Map<String, String> buildingNameMap = buildingRepository.findAllById(buildingIds)
        .stream()
        .collect(Collectors.toMap(
            Building::getBuildingId,
            Building::getBuildingName
        ));

    rooms.forEach(room -> 
        room.setBuildingName(buildingNameMap.get(room.getBuildingId()))
    );
}

	// public Page<Room> search(String search, Pageable pageable) {
	// 	// TODO Auto-generated method stub
	// 	return repository.search(search,pageable);
	// }
	 public Page<Room> search(String search, Pageable pageable) {
        Page<Room> rooms = repository.search(search, pageable);
        
        rooms.getContent().forEach(room -> {
            if (room.getBuildingId() != null) {
                buildingRepository.findById(room.getBuildingId())
                    .ifPresent(building -> 
                        room.setBuildingName(building.getBuildingName())
                    );
            }
        });
        
        return rooms;
    }
}
