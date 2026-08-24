export interface ApiFeederList {
  id: number;
  partNumber: string;
  plateRevision: string;
  feederListRevision: string;
  bomRevision: string;
  isCreatedByLastBom: boolean;
  userCreation: string;
  versionFile: string;
  group: string | null;
  feederListImport: Object | null;
  creationDate: string;
  bomUpdated: string;
  feederListGenerated: string;
  status: string;
}
