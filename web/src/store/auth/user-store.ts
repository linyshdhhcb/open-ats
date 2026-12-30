/*
 * 登录用户
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { LocationQuery, RouteLocationNormalized } from 'vue-router';
import type { SessionInfo } from '/@/types/auth/login-types';
import type { MenuEntry } from '/@/types/permission/menu-types';
import cloneDeep from 'lodash/cloneDeep.js';
import isEmpty from 'lodash/isEmpty.js';
import { defineStore } from 'pinia';
import localKey from '/@/constants/storage-key-constants';
import { HOME_PAGE_NAME } from '/@/constants/home-constants';
import { MENU_TYPE_ENUM } from '/@/constants/permission/menu-constants';
import { messageApi } from '/@/api/notification/message-api';
import { errorReporter } from '/@/utils/error-reporting-utils';
import { localRead, localSave, localRemove } from '/@/utils/local-storage-utils';

type ParentMenu = { name: string; title: string };
export interface NavTag {
  menuName: string;
  menuTitle: string;
  menuQuery?: LocationQuery;
  menuIcon?: string;
  fromMenuName?: string;
  fromMenuQuery?: LocationQuery;
}

function storedTags(): NavTag[] {
  const saved = localRead(localKey.USER_TAG_NAV);
  if (!saved) return [];
  try {
    const value: unknown = JSON.parse(saved);
    return Array.isArray(value) ? value.filter((tag) => typeof tag?.menuName === 'string' && typeof tag.menuTitle === 'string') : [];
  } catch {
    return [];
  }
}

export const useUserStore = defineStore({
  id: 'userStore',
  state: () => ({
    // 窗口只使用自己加载资料时的登录。其他窗口换号后需要重新初始化路由。
    token: localRead(localKey.USER_TOKEN),
    //员工id
    employeeId: 0,
    // 头像
    avatar: '',
    avatarVersion: 0,
    //登录名
    loginName: '',
    //姓名
    actualName: '',
    //手机号
    phone: '',
    //部门id
    departmentId: 0,
    //部门名词
    departmentName: '',
    //是否需要修改密码
    needUpdatePwdFlag: false,
    //是否为超级管理员
    administratorFlag: false,
    //上次登录ip
    lastLoginIp: '',
    //上次登录ip地区
    lastLoginIpRegion: '',
    //上次登录 设备
    lastLoginUserAgent: '',
    //上次登录时间
    lastLoginTime: '',
    //左侧菜单树形结构
    menuTree: Array<MenuEntry>(),
    //存在页面路由的菜单集合
    menuRouterList: Array<MenuEntry>(),
    //父类菜单集合
    menuParentIdListMap: new Map<string, ParentMenu[]>(),
    // 功能点集合
    pointsList: Array<MenuEntry>(),
    // 标签页
    tagNav: storedTags(),
    // 缓存
    keepAliveIncludes: Array<string>(),
    // 未读消息数量
    unreadMessageCount: 0,
    unreadRequest: 0,
  }),
  getters: {
    getToken(state) {
      return state.token;
    },
    //菜单树
    getMenuTree(state) {
      return state.menuTree;
    },
    //菜单的路由
    getMenuRouterList(state) {
      return state.menuRouterList;
    },
    //菜单的父级id
    getMenuParentIdListMap(state) {
      return state.menuParentIdListMap;
    },
    //功能点
    getPointList(state) {
      return state.pointsList;
    },
    //标签页
    getTagNav(state) {
      let tagNavList = cloneDeep(state.tagNav) || [];
      tagNavList.unshift({
        menuName: HOME_PAGE_NAME,
        menuTitle: '首页',
      });
      return tagNavList;
    },
  },

  actions: {
    isCurrentSession(expected?: string) {
      return (expected === undefined || expected === this.token) && this.token === localRead(localKey.USER_TOKEN);
    },
    logout(expected: string) {
      if (!this.isCurrentSession(expected)) return false;
      localRemove(localKey.USER_TOKEN);
      localRemove(localKey.USER_POINTS);
      localRemove(localKey.USER_TAG_NAV);
      localRemove(localKey.APP_CONFIG);
      this.$reset();
      return true;
    },
    startSession(data: SessionInfo) {
      if (!data.token || !this.isCurrentSession('')) return false;
      localSave(localKey.USER_TOKEN, data.token);
      this.token = data.token;
      return this.setUserLoginInfo(data);
    },
    // 查询未读消息数量
    async queryUnreadMessageCount() {
      try {
        const token = this.token;
        const request = ++this.unreadRequest;
        const result = await messageApi.getUnreadCount();
        if (this.unreadRequest === request && this.isCurrentSession(token)) this.unreadMessageCount = result.data;
      } catch (e) {
        errorReporter.captureError(e);
      }
    },
    //设置登录信息
    setUserLoginInfo(data: SessionInfo) {
      if (!data.token || !this.isCurrentSession(data.token)) return false;
      // 用户基本信息
      this.employeeId = data.employeeId;
      this.avatar = data.avatar;
      this.loginName = data.loginName;
      this.actualName = data.actualName;
      this.phone = data.phone;
      this.departmentId = data.departmentId;
      this.departmentName = data.departmentName;
      this.needUpdatePwdFlag = data.needUpdatePwdFlag;
      this.administratorFlag = data.administratorFlag;
      this.lastLoginIp = data.lastLoginIp;
      this.lastLoginIpRegion = data.lastLoginIpRegion;
      this.lastLoginUserAgent = data.lastLoginUserAgent;
      this.lastLoginTime = data.lastLoginTime;

      //菜单权限
      this.menuTree = buildMenuTree(data.menuList);

      //拥有路由的菜单
      this.menuRouterList = data.menuList.filter((e) => e.path || e.frameUrl);

      //父级菜单集合
      this.menuParentIdListMap = buildMenuParentIdListMap(this.menuTree);

      //功能点
      this.pointsList = data.menuList.filter((menu) => menu.menuType === MENU_TYPE_ENUM.POINTS.value && menu.visibleFlag && !menu.disabledFlag);

      // 获取用户未读消息
      this.queryUnreadMessageCount();
      return true;
    },

    //设置标签页
    setTagNav(route: RouteLocationNormalized, from: RouteLocationNormalized) {
      if (!this.isCurrentSession()) return;
      // name唯一标识
      let name = route.name;
      if (typeof name !== 'string' || !name || name === HOME_PAGE_NAME || name === '403' || name === '404') {
        return;
      }
      let findTag = (this.tagNav || []).find((e) => e.menuName === name);
      if (findTag) {
        findTag.fromMenuName = typeof from.name === 'string' ? from.name : undefined;
        findTag.fromMenuQuery = from.query;
        findTag.menuQuery = route.query;
      } else {
        this.tagNav.push({
          menuName: name,
          menuTitle: route.meta.title ?? name,
          menuQuery: route.query,
          menuIcon: route.meta.icon,
          fromMenuName: typeof from.name === 'string' ? from.name : undefined,
          fromMenuQuery: from.query,
        });
      }
      localSave(localKey.USER_TAG_NAV, JSON.stringify(this.tagNav));
    },
    //关闭标签页
    closeTagNav(menuName: string | null, closeAll = false) {
      if (!this.isCurrentSession()) return;
      if (isEmpty(this.getTagNav)) return;
      if (closeAll && !menuName) {
        this.tagNav = [];
        this.clearKeepAliveIncludes();
      } else {
        let findIndex = (this.tagNav || []).findIndex((e) => e.menuName === menuName);
        if (closeAll) {
          if (findIndex === -1) {
            this.tagNav = [];
            this.clearKeepAliveIncludes();
          } else {
            let tagNavElement = (this.tagNav || [])[findIndex];
            this.tagNav = [tagNavElement];
            this.clearKeepAliveIncludes(tagNavElement.menuName);
          }
        } else {
          if (findIndex !== -1) this.tagNav.splice(findIndex, 1);
          this.deleteKeepAliveIncludes(menuName);
        }
      }
      localSave(localKey.USER_TAG_NAV, JSON.stringify(this.tagNav));
    },
    // 加入缓存
    pushKeepAliveIncludes(val?: string | null) {
      if (!val) {
        return;
      }
      if (!this.keepAliveIncludes) {
        this.keepAliveIncludes = [];
      }
      if (this.keepAliveIncludes.length < 30) {
        let number = this.keepAliveIncludes.findIndex((e) => e === val);
        if (number === -1) {
          this.keepAliveIncludes.push(val);
        }
      }
    },
    // 删除缓存
    deleteKeepAliveIncludes(val?: string | null) {
      if (!this.keepAliveIncludes || !val) {
        return;
      }
      let number = this.keepAliveIncludes.findIndex((e) => e === val);
      if (number !== -1) {
        this.keepAliveIncludes.splice(number, 1);
      }
    },
    // 清空缓存
    clearKeepAliveIncludes(val?: string | null) {
      if (!val || !this.keepAliveIncludes.includes(val)) {
        this.keepAliveIncludes = [];
        return;
      }
      this.keepAliveIncludes = [val];
    },
  },
});

/**
 * 构建菜单父级集合
 */
function buildMenuParentIdListMap(menuTree: MenuEntry[]) {
  let menuParentIdListMap = new Map<string, ParentMenu[]>();
  recursiveBuildMenuParentIdListMap(menuTree, [], menuParentIdListMap);
  return menuParentIdListMap;
}

function recursiveBuildMenuParentIdListMap(menuList: MenuEntry[], parentMenuList: ParentMenu[], menuParentIdListMap: Map<string, ParentMenu[]>) {
  for (const e of menuList) {
    // 顶级parentMenuList清空
    if (e.parentId === 0) {
      parentMenuList = [];
    }
    let menuIdStr = e.menuId.toString();
    let cloneParentMenuList = cloneDeep(parentMenuList);
    if (e.children?.length && e.menuName) {
      // 递归
      cloneParentMenuList.push({ name: menuIdStr, title: e.menuName });
      recursiveBuildMenuParentIdListMap(e.children, cloneParentMenuList, menuParentIdListMap);
    } else {
      menuParentIdListMap.set(menuIdStr, cloneParentMenuList);
    }
  }
}

/**
 * 构建菜单树
 *
 * @param  menuList
 * @returns
 */
function buildMenuTree(menuList: MenuEntry[]) {
  //1 获取所有 有效的 目录和菜单
  let catalogAndMenuList = menuList.filter((menu) => menu.menuType !== MENU_TYPE_ENUM.POINTS.value && menu.visibleFlag && !menu.disabledFlag);

  //2 获取顶级目录
  let topCatalogList = catalogAndMenuList.filter((menu) => menu.parentId === 0);
  for (const topCatalog of topCatalogList) {
    buildMenuChildren(topCatalog, catalogAndMenuList);
  }
  // The default catalog also hosts recruiting pages. Label only a recruiting-only projection.
  const hiring = new Set(['/recruiting/assignments', '/opening/list', '/candidate', '/application', '/interview', '/offer', '/referral', '/report']);
  return topCatalogList.map((item) =>
    item.menuName === '系统设置' && item.children?.length && item.children.every((child) => hiring.has(child.path ?? ''))
      ? { ...item, menuName: '招聘管理' }
      : item
  );
}

function buildMenuChildren(menu: MenuEntry, allMenuList: MenuEntry[]) {
  let children = allMenuList.filter((e) => e.parentId === menu.menuId);
  if (children.length === 0) {
    return;
  }
  menu.children = children;
  for (const item of children) {
    buildMenuChildren(item, allMenuList);
  }
}
