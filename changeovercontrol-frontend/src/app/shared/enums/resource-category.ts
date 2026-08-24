import {TranslateService} from '@ngx-translate/core';

export enum ResourceCategory {
  MAN = 'MAN',
  MACHINE = 'MACHINE',
  METHOD = 'METHOD',
  MATERIAL = 'MATERIAL',
  MEASUREMENT = 'MEASUREMENT',
  MOTHER_NATURE = 'MOTHER_NATURE',
}

export const RESOURCE_CATEGORY_ORDER: ResourceCategory[] = [
  ResourceCategory.MAN,
  ResourceCategory.MACHINE,
  ResourceCategory.METHOD,
  ResourceCategory.MATERIAL,
  ResourceCategory.MEASUREMENT,
  ResourceCategory.MOTHER_NATURE,
];

export interface ResourceCategoryOption {
  value: ResourceCategory;
  label: string;
}

export function resourceCategoryOptions(translate: TranslateService): ResourceCategoryOption[] {
  return RESOURCE_CATEGORY_ORDER.map(value => ({
    value,
    label: translate.instant(`resourceCategory.${value}`),
  }));
}
