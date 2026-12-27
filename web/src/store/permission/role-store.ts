/*
 * 角色
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { RoleMenuNode } from '/@/types/permission/role-types';
import isEmpty from 'lodash/isEmpty.js';
import { defineStore } from 'pinia';

export const useRoleStore = defineStore({
  id: 'role',
  state: () => ({
    checkedData: Array<number>(),
    treeMap: new Map<number, RoleMenuNode>(),
  }),

  actions: {
    // 初始化权限树选中数据
    initCheckedData(data: number[]) {
      this.checkedData = [...new Set(data)];
    },
    // 选中
    addCheckedData(data: number) {
      if (this.checkedData.some((e) => e === data)) {
        return;
      }
      this.checkedData.push(data);
    },
    // 选中本级以及子级
    addCheckedDataAndChildren(data: RoleMenuNode) {
      let findIndex = this.checkedData.findIndex((val) => val === data.menuId);
      if (data.menuId && findIndex === -1) {
        this.addCheckedData(data.menuId);
      }
      if (data.children) {
        data.children.forEach((item) => {
          this.addCheckedDataAndChildren(item);
        });
      }
    },
    // 取消选中
    deleteCheckedData(index: number) {
      this.checkedData.splice(index, 1);
    },
    // 取消选中本级以及子级
    deleteCheckedDataAndChildren(data: RoleMenuNode) {
      let findIndex = this.checkedData.findIndex((val) => val === data.menuId);
      if (findIndex !== -1) {
        this.deleteCheckedData(findIndex);
      }
      if (data.children) {
        data.children.forEach((item) => {
          this.deleteCheckedDataAndChildren(item);
        });
      }
    },
    // 初始化权限树对象
    initTreeMap(tree: RoleMenuNode[]) {
      for (let treeElement of tree) {
        if (!treeElement.menuId) {
          continue;
        }
        this.treeMap.set(treeElement.menuId, treeElement);
        if (treeElement.children && !isEmpty(treeElement.children)) {
          this.initTreeMap(treeElement.children);
        }
      }
    },
    // 选中上一级
    selectUpperLevel(module: RoleMenuNode) {
      // 拿到上级key
      let parentId = module.parentId;
      if (!parentId) {
        return;
      }
      // 从权限树对象 获取该父级对象
      let parentModule = this.treeMap.get(parentId);
      if (!parentModule) {
        return;
      }
      // 选中父级
      let parentIndex = this.checkedData.findIndex((e) => parentModule.menuId === e);
      if (parentModule.menuId && parentIndex === -1) {
        this.addCheckedData(parentModule.menuId);
      }
      // 如果上级还有上级 则进行递归
      if (parentModule.parentId) {
        this.selectUpperLevel(parentModule);
      }
    },
  },
});
