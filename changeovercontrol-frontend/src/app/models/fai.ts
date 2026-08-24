import {FaiItemEnum} from '../shared/enums/FaiItemEnum';

export interface IFaiItemAnswer {
  id: number;
  type: FaiItemEnum;
}

export interface IFaiGroupItem {
  id: number;
  description: string;
  answers: IFaiItemAnswer[];
  saved?: boolean;
}

export interface IFaiSectionGroup {
  id: number;
  name: string;
  items: IFaiGroupItem[];
  saved?: boolean;
}

export interface IFaiSection {
  id: number;
  name: string;
  groups: IFaiSectionGroup[];
  saved?: boolean;
}

export interface IFai {
  id: number;
  lineSmt: number;
  workShift: number;
  productPN: number;
  revPCB: string;
  createdBy: string;
  observations: string;
  sections: IFaiSection[];
}
