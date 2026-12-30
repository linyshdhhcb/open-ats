import type { App } from 'vue';
import {
  Alert, AutoComplete, Avatar, BackTop, Badge, Breadcrumb, Button, Calendar, Card, Checkbox, Col, ConfigProvider,
  DatePicker, Descriptions, Divider, Drawer, Dropdown, Empty, Form, Image, Input, InputNumber, Layout,
  List, Menu, Modal, Pagination, Popconfirm, Popover, Radio, Result, Row, Select, Slider, Space, Spin,
  StyleProvider, Switch, Table, Tabs, Tag, Timeline, TimePicker, Tooltip, Tree, TreeSelect, Typography, Upload,
  message, notification,
} from 'ant-design-vue';

export function installAntComponents(app: App) {
  // Keep this list in sync with the a-* components used in templates. Each family installs its children.
  for (const component of [
    Alert, AutoComplete, Avatar, Badge, Breadcrumb, Button, Calendar, Card, Checkbox, Col, ConfigProvider, DatePicker,
    Descriptions, Divider, Drawer, Dropdown, Empty, Form, Image, Input, InputNumber, Layout, List, Menu,
    Modal, Pagination, Popconfirm, Popover, Radio, Result, Row, Select, Slider, Space, Spin, Switch, Table,
    Tabs, Tag, Timeline, TimePicker, Tooltip, Tree, TreeSelect, Typography, Upload, StyleProvider,
  ]) {
    app.use(component);
  }
  app.component('ABackTop', BackTop);
  Object.assign(app.config.globalProperties, {
    $message: message,
    $notification: notification,
    $info: Modal.info,
    $success: Modal.success,
    $error: Modal.error,
    $warning: Modal.warning,
    $confirm: Modal.confirm,
    $destroyAll: Modal.destroyAll,
  });
}
