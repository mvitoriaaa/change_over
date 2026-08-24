
export interface ApiWf {
  id: number;
  priority: number;
  woSapNumber: string | null;
  partNumber: string;
  group: string | null;
  smtLine: string;
  feederList: boolean;
  wf: boolean | null;
  openedAt: string;
  wf_export: string | null;
  bomImport: string | null;
  feederImport: string | null;
  wfStatus: string;
  wfVersion: string;
}
