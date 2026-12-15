# Backend API Implementation Guide

This guide provides implementation examples and best practices for the audit system backend APIs.

## Implementation Priority

### Phase 1: Core Audit Logging (HIGH PRIORITY)
1. `POST /rest/api/v1/audit/log` - Create audit log
2. `GET /rest/api/v1/audit/logs` - Query audit logs
3. `GET /rest/api/v1/audit/log/{id}` - Get single audit log

### Phase 2: COI Management (HIGH PRIORITY)
1. `POST /rest/api/v1/conflict-of-interest/declare` - Submit COI
2. `GET /rest/api/v1/conflict-of-interest/user/{userId}` - Get user conflicts
3. `GET /rest/api/v1/conflict-of-interest/check` - Check conflict
4. `POST /rest/api/v1/conflict-of-interest/review/{id}` - Review COI

### Phase 3: Immutable Logs (MEDIUM PRIORITY)
1. `POST /rest/api/v1/audit/immutable` - Create immutable log
2. `GET /rest/api/v1/audit/verify/{logId}` - Verify integrity
3. `GET /rest/api/v1/audit/chain/{entityType}/{entityId}` - Get audit chain

### Phase 4: Reports (LOW PRIORITY - Can be client-side)
1. `GET /rest/api/v1/audit/report/{type}` - Generate report (optional)

## Java Spring Boot Implementation Example

### 1. Audit Log Controller

```java
@RestController
@RequestMapping("/rest/api/v1/audit")
@CrossOrigin(origins = "*")
public class AuditLogController {
    
    @Autowired
    private AuditLogService auditLogService;
    
    @PostMapping("/log")
    public ResponseEntity<?> createAuditLog(@RequestBody AuditLogDTO auditLogDTO) {
        try {
            // Get user from security context
            String userId = SecurityContextHolder.getContext()
                .getAuthentication().getName();
            
            // Set user info if not provided
            if (auditLogDTO.getUserId() == null) {
                auditLogDTO.setUserId(userId);
            }
            
            // Set IP address from request
            HttpServletRequest request = ((ServletRequestAttributes) 
                RequestContextHolder.currentRequestAttributes()).getRequest();
            if (auditLogDTO.getIpAddress() == null) {
                auditLogDTO.setIpAddress(getClientIpAddress(request));
            }
            
            AuditLog auditLog = auditLogService.createAuditLog(auditLogDTO);
            
            return ResponseEntity.ok(new ApiResponse<>(
                "0000", 
                "Audit log created successfully", 
                auditLog
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ApiResponse<>(
                "1005", 
                "Error creating audit log: " + e.getMessage(), 
                null
            ));
        }
    }
    
    @GetMapping("/logs")
    public ResponseEntity<?> queryAuditLogs(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "20") int pageSize) {
        
        try {
            AuditLogFilter filter = new AuditLogFilter();
            filter.setStartDate(parseDate(startDate));
            filter.setEndDate(parseDate(endDate));
            filter.setUserId(userId);
            filter.setAction(action);
            filter.setEntityType(entityType);
            filter.setEntityId(entityId);
            filter.setPage(page);
            filter.setPageSize(pageSize);
            
            Page<AuditLog> logs = auditLogService.queryAuditLogs(filter);
            
            return ResponseEntity.ok(new ApiResponse<>(
                "0000",
                "Success",
                logs.getContent()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ApiResponse<>(
                "1005",
                "Error querying audit logs: " + e.getMessage(),
                null
            ));
        }
    }
    
    @GetMapping("/log/{id}")
    public ResponseEntity<?> getAuditLog(@PathVariable String id) {
        try {
            AuditLog log = auditLogService.getAuditLogById(id);
            if (log == null) {
                return ResponseEntity.status(404).body(new ApiResponse<>(
                    "1002",
                    "Audit log not found",
                    null
                ));
            }
            return ResponseEntity.ok(new ApiResponse<>(
                "0000",
                "Success",
                log
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ApiResponse<>(
                "1005",
                "Error getting audit log: " + e.getMessage(),
                null
            ));
        }
    }
    
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
```

### 2. Audit Log Service

```java
@Service
public class AuditLogService {
    
    @Autowired
    private AuditLogRepository auditLogRepository;
    
    public AuditLog createAuditLog(AuditLogDTO dto) {
        AuditLog auditLog = new AuditLog();
        auditLog.setId(UUID.randomUUID().toString());
        auditLog.setUserId(dto.getUserId());
        auditLog.setUserName(dto.getUserName());
        auditLog.setUserEmail(dto.getUserEmail());
        auditLog.setAction(dto.getAction());
        auditLog.setEntityType(dto.getEntityType());
        auditLog.setEntityId(dto.getEntityId());
        auditLog.setEntityName(dto.getEntityName());
        auditLog.setTimestamp(dto.getTimestamp() != null ? 
            dto.getTimestamp() : new Date());
        auditLog.setIpAddress(dto.getIpAddress());
        auditLog.setUserAgent(dto.getUserAgent());
        auditLog.setSessionId(dto.getSessionId());
        auditLog.setBeforeValue(dto.getBeforeValue());
        auditLog.setAfterValue(dto.getAfterValue());
        auditLog.setResult(dto.getResult());
        auditLog.setErrorMessage(dto.getErrorMessage());
        auditLog.setMetadata(dto.getMetadata());
        auditLog.setOrganizationId(dto.getOrganizationId());
        auditLog.setDepartmentId(dto.getDepartmentId());
        
        return auditLogRepository.save(auditLog);
    }
    
    public Page<AuditLog> queryAuditLogs(AuditLogFilter filter) {
        Specification<AuditLog> spec = buildSpecification(filter);
        Pageable pageable = PageRequest.of(
            filter.getPage() - 1, 
            filter.getPageSize(),
            Sort.by(Sort.Direction.DESC, "timestamp")
        );
        return auditLogRepository.findAll(spec, pageable);
    }
    
    private Specification<AuditLog> buildSpecification(AuditLogFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            if (filter.getStartDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                    root.get("timestamp"), filter.getStartDate()));
            }
            if (filter.getEndDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(
                    root.get("timestamp"), filter.getEndDate()));
            }
            if (filter.getUserId() != null) {
                predicates.add(cb.equal(root.get("userId"), filter.getUserId()));
            }
            if (filter.getEntityType() != null) {
                predicates.add(cb.equal(
                    root.get("entityType"), filter.getEntityType()));
            }
            if (filter.getEntityId() != null) {
                predicates.add(cb.equal(
                    root.get("entityId"), filter.getEntityId()));
            }
            
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
```

### 3. Immutable Audit Log Implementation

```java
@Service
public class ImmutableAuditService {
    
    @Autowired
    private ImmutableAuditLogRepository immutableRepository;
    
    @Autowired
    private AuditLogRepository auditLogRepository;
    
    public ImmutableAuditLog createImmutableLog(String auditLogId) {
        AuditLog auditLog = auditLogRepository.findById(auditLogId)
            .orElseThrow(() -> new RuntimeException("Audit log not found"));
        
        // Get previous hash (last immutable log)
        String previousHash = getLastImmutableHash();
        
        // Create hash of current log
        String hash = calculateHash(auditLog, previousHash);
        
        ImmutableAuditLog immutableLog = new ImmutableAuditLog();
        immutableLog.setId(UUID.randomUUID().toString());
        immutableLog.setAuditLogId(auditLogId);
        immutableLog.setHash(hash);
        immutableLog.setPreviousHash(previousHash);
        immutableLog.setTimestamp(new Date());
        
        return immutableRepository.save(immutableLog);
    }
    
    private String calculateHash(AuditLog auditLog, String previousHash) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String data = auditLog.getId() + 
                         auditLog.getTimestamp().getTime() +
                         auditLog.getAction() +
                         auditLog.getEntityType() +
                         (auditLog.getEntityId() != null ? auditLog.getEntityId() : "") +
                         (previousHash != null ? previousHash : "");
            
            byte[] hashBytes = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error calculating hash", e);
        }
    }
    
    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
    
    public boolean verifyLogIntegrity(String logId) {
        ImmutableAuditLog log = immutableRepository.findById(logId)
            .orElseThrow(() -> new RuntimeException("Immutable log not found"));
        
        AuditLog auditLog = auditLogRepository.findById(log.getAuditLogId())
            .orElseThrow(() -> new RuntimeException("Audit log not found"));
        
        String calculatedHash = calculateHash(auditLog, log.getPreviousHash());
        return calculatedHash.equals(log.getHash());
    }
}
```

### 4. COI Controller

```java
@RestController
@RequestMapping("/rest/api/v1/conflict-of-interest")
@CrossOrigin(origins = "*")
public class ConflictOfInterestController {
    
    @Autowired
    private ConflictOfInterestService coiService;
    
    @PostMapping("/declare")
    public ResponseEntity<?> declareConflict(@RequestBody COIDeclarationDTO dto) {
        try {
            String userId = SecurityContextHolder.getContext()
                .getAuthentication().getName();
            
            if (dto.getUserId() == null) {
                dto.setUserId(userId);
            }
            
            ConflictOfInterest coi = coiService.declareConflict(dto);
            
            return ResponseEntity.ok(new ApiResponse<>(
                "0000",
                "Conflict of interest declared successfully",
                coi
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ApiResponse<>(
                "1005",
                "Error declaring conflict: " + e.getMessage(),
                null
            ));
        }
    }
    
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserConflicts(@PathVariable String userId) {
        try {
            List<ConflictOfInterest> conflicts = coiService.getUserConflicts(userId);
            return ResponseEntity.ok(new ApiResponse<>(
                "0000",
                "Success",
                conflicts
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ApiResponse<>(
                "1005",
                "Error getting conflicts: " + e.getMessage(),
                null
            ));
        }
    }
    
    @GetMapping("/check")
    public ResponseEntity<?> checkConflict(
            @RequestParam String userId,
            @RequestParam String entityType,
            @RequestParam String entityId) {
        try {
            ConflictOfInterestCheckResult result = coiService.checkConflict(
                userId, entityType, entityId);
            return ResponseEntity.ok(new ApiResponse<>(
                "0000",
                "Success",
                result
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ApiResponse<>(
                "1005",
                "Error checking conflict: " + e.getMessage(),
                null
            ));
        }
    }
    
    @PostMapping("/review/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> reviewConflict(
            @PathVariable String id,
            @RequestBody COIReviewDTO reviewDTO) {
        try {
            String reviewerId = SecurityContextHolder.getContext()
                .getAuthentication().getName();
            
            reviewDTO.setReviewedBy(reviewerId);
            reviewDTO.setReviewedDate(new Date());
            
            ConflictOfInterest coi = coiService.reviewConflict(id, reviewDTO);
            
            return ResponseEntity.ok(new ApiResponse<>(
                "0000",
                "Conflict reviewed successfully",
                coi
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(new ApiResponse<>(
                "1005",
                "Error reviewing conflict: " + e.getMessage(),
                null
            ));
        }
    }
}
```

## Node.js/Express Implementation Example

### 1. Audit Log Routes

```javascript
const express = require('express');
const router = express.Router();
const AuditLog = require('../models/AuditLog');

// Create audit log
router.post('/log', async (req, res) => {
  try {
    const auditLog = new AuditLog({
      id: require('uuid').v4(),
      userId: req.body.userId || req.user.id,
      userName: req.body.userName || req.user.name,
      userEmail: req.body.userEmail || req.user.email,
      action: req.body.action,
      entityType: req.body.entityType,
      entityId: req.body.entityId,
      entityName: req.body.entityName,
      timestamp: req.body.timestamp || new Date(),
      ipAddress: req.body.ipAddress || req.ip,
      userAgent: req.body.userAgent || req.get('user-agent'),
      sessionId: req.body.sessionId,
      beforeValue: req.body.beforeValue,
      afterValue: req.body.afterValue,
      result: req.body.result,
      errorMessage: req.body.errorMessage,
      metadata: req.body.metadata,
      organizationId: req.body.organizationId,
      departmentId: req.body.departmentId
    });
    
    await auditLog.save();
    
    res.json({
      code: '0000',
      message: 'Audit log created successfully',
      data: auditLog
    });
  } catch (error) {
    res.status(500).json({
      code: '1005',
      message: 'Error creating audit log: ' + error.message,
      data: null
    });
  }
});

// Query audit logs
router.get('/logs', async (req, res) => {
  try {
    const filter = {};
    
    if (req.query.startDate) {
      filter.timestamp = { $gte: new Date(req.query.startDate) };
    }
    if (req.query.endDate) {
      filter.timestamp = { 
        ...filter.timestamp, 
        $lte: new Date(req.query.endDate) 
      };
    }
    if (req.query.userId) {
      filter.userId = req.query.userId;
    }
    if (req.query.entityType) {
      filter.entityType = req.query.entityType;
    }
    if (req.query.entityId) {
      filter.entityId = req.query.entityId;
    }
    
    const page = parseInt(req.query.page) || 1;
    const pageSize = parseInt(req.query.pageSize) || 20;
    const skip = (page - 1) * pageSize;
    
    const logs = await AuditLog.find(filter)
      .sort({ timestamp: -1 })
      .skip(skip)
      .limit(pageSize);
    
    const total = await AuditLog.countDocuments(filter);
    
    res.json({
      code: '0000',
      data: logs,
      total: total,
      page: page,
      pageSize: pageSize
    });
  } catch (error) {
    res.status(500).json({
      code: '1005',
      message: 'Error querying audit logs: ' + error.message,
      data: null
    });
  }
});

module.exports = router;
```

### 2. Immutable Log with SHA-256

```javascript
const crypto = require('crypto');
const ImmutableAuditLog = require('../models/ImmutableAuditLog');
const AuditLog = require('../models/AuditLog');

async function createImmutableLog(auditLogId) {
  const auditLog = await AuditLog.findById(auditLogId);
  if (!auditLog) {
    throw new Error('Audit log not found');
  }
  
  // Get previous hash
  const lastImmutable = await ImmutableAuditLog
    .findOne()
    .sort({ timestamp: -1 });
  const previousHash = lastImmutable ? lastImmutable.hash : null;
  
  // Calculate hash
  const hashData = [
    auditLog.id,
    auditLog.timestamp.getTime(),
    auditLog.action,
    auditLog.entityType,
    auditLog.entityId || '',
    previousHash || ''
  ].join('');
  
  const hash = crypto.createHash('sha256')
    .update(hashData)
    .digest('hex');
  
  const immutableLog = new ImmutableAuditLog({
    id: require('uuid').v4(),
    auditLogId: auditLogId,
    hash: hash,
    previousHash: previousHash,
    timestamp: new Date()
  });
  
  return await immutableLog.save();
}

async function verifyLogIntegrity(logId) {
  const immutableLog = await ImmutableAuditLog.findById(logId);
  if (!immutableLog) {
    return { verified: false, message: 'Log not found' };
  }
  
  const auditLog = await AuditLog.findById(immutableLog.auditLogId);
  if (!auditLog) {
    return { verified: false, message: 'Audit log not found' };
  }
  
  // Recalculate hash
  const hashData = [
    auditLog.id,
    auditLog.timestamp.getTime(),
    auditLog.action,
    auditLog.entityType,
    auditLog.entityId || '',
    immutableLog.previousHash || ''
  ].join('');
  
  const calculatedHash = crypto.createHash('sha256')
    .update(hashData)
    .digest('hex');
  
  const verified = calculatedHash === immutableLog.hash;
  
  return {
    verified: verified,
    message: verified ? 'Log integrity verified' : 'Log has been tampered with',
    data: {
      logId: logId,
      hash: immutableLog.hash,
      calculatedHash: calculatedHash,
      match: verified
    }
  };
}
```

## Response Format

All APIs should return responses in this format:

```json
{
  "code": "0000",
  "message": "Success message",
  "data": { ... }
}
```

### Response Codes
- `0000` - Success
- `1001` - Validation error
- `1002` - Not found
- `1003` - Unauthorized
- `1004` - Forbidden
- `1005` - Internal server error

## Security Considerations

1. **Authentication:** All endpoints require valid JWT token
2. **Authorization:** Admin-only endpoints (COI review) check for admin role
3. **Input Validation:** Validate all input parameters
4. **SQL Injection:** Use parameterized queries
5. **XSS Prevention:** Sanitize all user input
6. **Rate Limiting:** Implement rate limiting for audit log creation

## Performance Optimization

1. **Indexing:** Ensure all frequently queried fields are indexed
2. **Pagination:** Always use pagination for large result sets
3. **Caching:** Cache frequently accessed audit logs
4. **Archiving:** Archive old logs to separate table
5. **Async Processing:** Process immutable log creation asynchronously

## Testing

### Unit Tests
```java
@Test
public void testCreateAuditLog() {
    AuditLogDTO dto = new AuditLogDTO();
    dto.setAction("CREATE");
    dto.setEntityType("ASSET");
    dto.setResult("SUCCESS");
    
    AuditLog log = auditLogService.createAuditLog(dto);
    
    assertNotNull(log.getId());
    assertEquals("CREATE", log.getAction());
}
```

### Integration Tests
```java
@Test
public void testQueryAuditLogs() {
    // Create test logs
    createTestAuditLogs();
    
    AuditLogFilter filter = new AuditLogFilter();
    filter.setStartDate(DateUtils.addDays(new Date(), -7));
    filter.setEndDate(new Date());
    
    Page<AuditLog> logs = auditLogService.queryAuditLogs(filter);
    
    assertTrue(logs.getTotalElements() > 0);
}
```

## Deployment Checklist

- [ ] Database tables created
- [ ] Indexes created
- [ ] API endpoints implemented
- [ ] Authentication/authorization configured
- [ ] Error handling implemented
- [ ] Logging configured
- [ ] Performance tested
- [ ] Security tested
- [ ] Documentation updated
