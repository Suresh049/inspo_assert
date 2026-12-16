package com.stanbic.botswana.assetmonitor.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "reader_gateways")
public class ReaderGateway {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String readerCode;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String technology; // UHF_RFID, BLE_GATEWAY, HYBRID

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "zone_id", nullable = false)
    private LocationZone zone;

    private String ipAddress;
    private String status; // ONLINE, OFFLINE, DEGRADED
    private Integer rssiThreshold;
    private Integer offlineBufferedCount = 0;
    private Instant lastHeartbeatAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReaderCode() { return readerCode; }
    public void setReaderCode(String readerCode) { this.readerCode = readerCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getTechnology() { return technology; }
    public void setTechnology(String technology) { this.technology = technology; }

    public LocationZone getZone() { return zone; }
    public void setZone(LocationZone zone) { this.zone = zone; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getRssiThreshold() { return rssiThreshold; }
    public void setRssiThreshold(Integer rssiThreshold) { this.rssiThreshold = rssiThreshold; }

    public Instant getLastHeartbeatAt() { return lastHeartbeatAt; }
    public void setLastHeartbeatAt(Instant lastHeartbeatAt) { this.lastHeartbeatAt = lastHeartbeatAt; }

    public Integer getOfflineBufferedCount() { return offlineBufferedCount; }
    public void setOfflineBufferedCount(Integer offlineBufferedCount) { this.offlineBufferedCount = offlineBufferedCount; }
}
