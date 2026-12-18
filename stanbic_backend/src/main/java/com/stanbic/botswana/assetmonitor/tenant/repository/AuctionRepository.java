package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.Auction;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class AuctionRepository {

    private static final org.jooq.Table<?> TBL = table("auctions");
    private final MultiTenantDslContextFactory dslFactory;

    public AuctionRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public Auction save(Auction a) {
        if (a.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("auction_code"), field("title"),
                            field("asset_tag"), field("asset_name"), field("reserve_price_bwp"),
                            field("highest_bid_bwp"), field("winning_bidder_name"), field("status"),
                            field("start_date"), field("end_date"), field("created_at"))
                    .values(a.getOrgId(), a.getAuctionCode(), a.getTitle(),
                            a.getAssetTag(), a.getAssetName(), a.getReservePriceBwp(),
                            a.getHighestBidBwp(), a.getWinningBidderName(), a.getStatus(),
                            JooqRecordHelper.toTimestamp(a.getStartDate()),
                            JooqRecordHelper.toTimestamp(a.getEndDate()),
                            JooqRecordHelper.toTimestamp(a.getCreatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                a.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), a.getOrgId())
                    .set(field("auction_code"), a.getAuctionCode())
                    .set(field("title"), a.getTitle())
                    .set(field("asset_tag"), a.getAssetTag())
                    .set(field("asset_name"), a.getAssetName())
                    .set(field("reserve_price_bwp"), a.getReservePriceBwp())
                    .set(field("highest_bid_bwp"), a.getHighestBidBwp())
                    .set(field("winning_bidder_name"), a.getWinningBidderName())
                    .set(field("status"), a.getStatus())
                    .set(field("start_date"), JooqRecordHelper.toTimestamp(a.getStartDate()))
                    .set(field("end_date"), JooqRecordHelper.toTimestamp(a.getEndDate()))
                    .where(field("id").eq(a.getId()))
                    .execute();
        }
        return a;
    }

    public List<Auction> findByOrgIdOrderByCreatedAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("created_at").desc())
                .fetch(this::map);
    }

    public Optional<Auction> findByIdAndOrgId(Long id, String orgId) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL)
                .where(field("id").eq(id).and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    private Auction map(Record r) {
        Auction a = new Auction();
        a.setId(JooqRecordHelper.toLong(r, "id"));
        a.setOrgId(JooqRecordHelper.str(r, "org_id"));
        a.setAuctionCode(JooqRecordHelper.str(r, "auction_code"));
        a.setTitle(JooqRecordHelper.str(r, "title"));
        a.setAssetTag(JooqRecordHelper.str(r, "asset_tag"));
        a.setAssetName(JooqRecordHelper.str(r, "asset_name"));
        a.setReservePriceBwp(JooqRecordHelper.toBigDecimal(r, "reserve_price_bwp"));
        a.setHighestBidBwp(JooqRecordHelper.toBigDecimal(r, "highest_bid_bwp"));
        a.setWinningBidderName(JooqRecordHelper.str(r, "winning_bidder_name"));
        a.setStatus(JooqRecordHelper.str(r, "status"));
        a.setStartDate(JooqRecordHelper.toInstant(r, "start_date"));
        a.setEndDate(JooqRecordHelper.toInstant(r, "end_date"));
        a.setCreatedAt(JooqRecordHelper.toInstant(r, "created_at"));
        return a;
    }
}
