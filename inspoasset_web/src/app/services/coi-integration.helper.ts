import { Injectable } from '@angular/core';
import { ConflictOfInterestService } from './conflict-of-interest.service';
import { NotifierService } from 'angular-notifier';
import Swal from 'sweetalert2';

/**
 * COI Integration Helper
 * Provides helper methods for integrating COI checks into various workflows
 */
@Injectable({
  providedIn: 'root'
})
export class COIIntegrationHelper {
  constructor(
    private coiService: ConflictOfInterestService,
    private notifier: NotifierService
  ) {}

  /**
   * Check COI before vendor selection
   * @param vendorId Vendor ID
   * @param vendorName Vendor name
   * @returns Promise<boolean> - true if no conflict, false if conflict exists
   */
  async checkVendorSelection(vendorId: string, vendorName?: string): Promise<boolean> {
    try {
      const conflictCheck = await this.coiService.checkCurrentUserConflict('VENDOR', vendorId);
      
      if (conflictCheck.hasConflict && conflictCheck.conflicts.length > 0) {
        const conflict = conflictCheck.conflicts[0];
        
        await Swal.fire({
          title: 'Conflict of Interest Detected',
          html: `
            <p>You have a declared conflict of interest with this vendor:</p>
            <p><strong>${vendorName || vendorId}</strong></p>
            <p>Relationship: ${conflict.relationship}</p>
            <p>Status: ${conflict.status}</p>
            <p>You may not be able to proceed with this selection.</p>
          `,
          icon: 'warning',
          showCancelButton: true,
          confirmButtonText: 'Continue Anyway',
          cancelButtonText: 'Cancel',
          confirmButtonColor: '#dc3545'
        }).then((result) => {
          if (!result.isConfirmed) {
            return false;
          }
        });
        
        // Log the attempt to proceed despite conflict
        this.notifier.notify('warning', 'Proceeding despite conflict of interest');
        return true; // User chose to continue
      }
      
      return true; // No conflict
    } catch (error) {
      console.error('Error checking vendor COI:', error);
      // On error, allow selection (fail open)
      return true;
    }
  }

  /**
   * Check COI before contract approval
   * @param contractId Contract ID
   * @param vendorId Vendor ID
   * @param vendorName Vendor name
   * @returns Promise<boolean> - true if approval allowed, false if blocked
   */
  async checkContractApproval(
    contractId: string,
    vendorId: string,
    vendorName?: string
  ): Promise<boolean> {
    try {
      const conflictCheck = await this.coiService.checkCurrentUserConflict('VENDOR', vendorId);
      
      if (conflictCheck.hasConflict) {
        const conflict = conflictCheck.conflicts[0];
        
        if (conflict.status === 'APPROVED' || conflict.status === 'PENDING') {
          await Swal.fire({
            title: 'Cannot Approve Contract',
            html: `
              <p>You have an active conflict of interest with the vendor:</p>
              <p><strong>${vendorName || vendorId}</strong></p>
              <p>You cannot approve contracts with vendors where you have a declared conflict.</p>
              <p>Please assign this approval to another authorized user.</p>
            `,
            icon: 'error',
            confirmButtonText: 'OK'
          });
          
          return false; // Block approval
        }
      }
      
      return true; // Allow approval
    } catch (error) {
      console.error('Error checking contract approval COI:', error);
      // On error, allow approval (fail open)
      return true;
    }
  }

  /**
   * Check COI before workflow approval
   * @param entityType Entity type
   * @param entityId Entity ID
   * @param entityName Entity name
   * @returns Promise<boolean> - true if approval allowed
   */
  async checkWorkflowApproval(
    entityType: string,
    entityId: string,
    entityName?: string
  ): Promise<boolean> {
    try {
      const conflictCheck = await this.coiService.checkCurrentUserConflict(entityType, entityId);
      
      if (conflictCheck.hasConflict) {
        const conflict = conflictCheck.conflicts[0];
        
        if (conflict.status === 'APPROVED' || conflict.status === 'PENDING') {
          this.notifier.notify('error', 
            `Cannot approve: Conflict of interest with ${entityName || entityId}`
          );
          return false; // Block approval
        }
      }
      
      return true; // Allow approval
    } catch (error) {
      console.error('Error checking workflow approval COI:', error);
      return true; // Fail open
    }
  }

  /**
   * Prompt user to declare COI if not already declared
   * @param entityType Entity type
   * @param entityId Entity ID
   * @param entityName Entity name
   * @returns Promise<boolean> - true if user wants to declare
   */
  async promptCOIDeclaration(
    entityType: string,
    entityId: string,
    entityName?: string
  ): Promise<boolean> {
    try {
      const result = await Swal.fire({
        title: 'Declare Conflict of Interest?',
        html: `
          <p>Do you have a conflict of interest with:</p>
          <p><strong>${entityName || entityId}</strong></p>
        `,
        icon: 'question',
        showCancelButton: true,
        confirmButtonText: 'Yes, Declare COI',
        cancelButtonText: 'No Conflict'
      });

      return result.isConfirmed;
    } catch (error) {
      console.error('Error prompting COI declaration:', error);
      return false;
    }
  }
}
