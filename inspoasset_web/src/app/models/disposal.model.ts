/**
 * Disposal Management Models
 * TypeScript interfaces for disposal-related entities
 */

export interface DisposalMethod {
  disposalMethodId?: string;
  methodCode: string;
  methodName: string;
  description?: string;
  isActive: boolean;
  requiresApproval: boolean;
  requiresCertification: boolean;
  allowedLegalStatuses?: string[];
  status?: string;
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface DisposalEligibilityResult {
  eligible: boolean;
  reason: string;
  requiredActions: string[];
  assetLegalStatus?: string;
  assetLifecycleStatus?: string;
  disposalMethodName?: string;
}

export interface EligibilityCheckRequest {
  assetId: string;
  disposalMethodId: string;
}

export interface Auction {
  auctionId?: string;
  auctionNumber?: string;
  auctionName: string;
  scheduledDate: Date;
  startTime?: string;
  endTime?: string;
  location?: string;
  status: string; // SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
  notes?: string;
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface AuctionLot {
  lotId?: string;
  auctionId: string;
  lotNumber: string;
  assetId: string;
  startingBid?: number;
  reservePrice?: number;
  currentBid?: number;
  status: string; // PENDING, ACTIVE, SOLD, UNSOLD, WITHDRAWN
  description?: string;
  notes?: string;
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface Bidder {
  bidderId?: string;
  bidderNumber?: string;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  address?: string;
  registrationDate?: Date;
  status: string; // ACTIVE, SUSPENDED, BLACKLISTED
  complianceStatus: string; // COMPLIANT, NON_COMPLIANT, PENDING
  notes?: string;
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface BidderCompliance {
  complianceId?: string;
  bidderId: string;
  checkType: string; // BACKGROUND_CHECK, TAX_CLEARANCE, LICENSE_VERIFICATION
  checkDate: Date;
  status: string; // PASSED, FAILED, PENDING
  expiryDate?: Date;
  verifiedBy?: string;
  notes?: string;
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface Bid {
  bidId?: string;
  lotId: string;
  bidderId: string;
  bidAmount: number;
  bidTime: Date;
  status: string; // ACTIVE, WITHDRAWN, WINNING, OUTBID
  notes?: string;
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface DisposalRecord {
  disposalId?: string;
  assetId: string;
  disposalMethodId: string;
  disposalDate: Date;
  disposalStatus: string; // PENDING, IN_PROGRESS, COMPLETED, CANCELLED
  disposedTo?: string;
  recoveredValue?: number;
  estimatedValue?: number;
  variance?: number;
  certificationNumber?: string;
  certifiedBy?: string;
  certificationDate?: Date;
  certificateDocumentId?: string;
  notes?: string;
  
  // Auction-specific fields
  auctionId?: string;
  lotId?: string;
  winningBidderId?: string;
  winningBidAmount?: number;
  
  // Transfer-specific fields
  transferTo?: string;
  transferReason?: string;
  
  // Destruction-specific fields
  destructionMethod?: string;
  destructionWitness?: string;
  destructionCertificate?: string;
  
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface DisposalCertificate {
  certificateId?: string;
  disposalId: string;
  certificateNumber: string;
  certificateType: string; // DISPOSAL, DESTRUCTION, TRANSFER, AUCTION
  issuedDate: Date;
  issuedBy: string;
  certificateDocumentId?: string;
  status: string; // DRAFT, ISSUED, REVOKED
  notes?: string;
  orgId?: string;
  createdBy?: string;
  createdDate?: Date;
  updatedBy?: string;
  updatedDate?: Date;
}

export interface DisposalOutcomeRequest {
  recoveredValue?: number;
  disposedTo?: string;
  notes?: string;
}

export interface CertificateGenerationRequest {
  certificateType?: string;
}
