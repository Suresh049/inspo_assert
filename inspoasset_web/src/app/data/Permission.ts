export class Permission{
    create!:boolean;
    edit!:boolean;
    view!:boolean;
    delete!:boolean;
    uploadFile?:boolean;
    downloadFile?:boolean;
    // Audit permissions
    viewAuditLogs?:boolean;
    exportAuditLogs?:boolean;
    manageCOI?:boolean;
    reviewCOI?:boolean;
}
