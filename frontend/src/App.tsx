import React, { useState } from 'react';
import { Routes, Route, Navigate, useNavigate, useLocation } from 'react-router-dom';
import { Layout, Menu, theme } from 'antd';
import {
  FileTextOutlined,
  FileListOutlined,
  AuditOutlined,
  SettingOutlined,
  BarChartOutlined,
} from '@ant-design/icons';
import ExpenseReportForm from './pages/ExpenseReportForm';
import MyReports from './pages/MyReports';
import ReviewWorkbench from './pages/ReviewWorkbench';
import AdminPanel from './pages/AdminPanel';

const { Sider, Content, Header } = Layout;

const App: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const [collapsed, setCollapsed] = useState(false);
  const {
    token: { colorBgContainer },
  } = theme.useToken();

  const menuItems = [
    {
      key: '/reports/new',
      icon: <FileTextOutlined />,
      label: '报销申请',
      onClick: () => navigate('/reports/new'),
    },
    {
      key: '/reports/my',
      icon: <FileListOutlined />,
      label: '我的报销',
      onClick: () => navigate('/reports/my'),
    },
    {
      key: '/review',
      icon: <AuditOutlined />,
      label: '财务审核',
      onClick: () => navigate('/review'),
    },
    {
      key: '/admin',
      icon: <SettingOutlined />,
      label: '管理后台',
      onClick: () => navigate('/admin'),
    },
  ];

  const getSelectedKeys = () => {
    const path = location.pathname;
    if (path.startsWith('/reports/new')) return ['/reports/new'];
    if (path.startsWith('/reports/my') || path.startsWith('/reports/detail')) return ['/reports/my'];
    if (path.startsWith('/review')) return ['/review'];
    if (path.startsWith('/admin')) return ['/admin'];
    return ['/reports/new'];
  };

  return (
    <Layout style={{ minHeight: '100vh' }} className="main-layout">
      <Sider
        collapsible
        collapsed={collapsed}
        onCollapse={(value) => setCollapsed(value)}
        width={220}
        style={{ background: colorBgContainer }}
      >
        <div style={{ height: 64, display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 18, fontWeight: 'bold', color: '#1890ff' }}>
          {collapsed ? '报销' : '差旅报销系统'}
        </div>
        <Menu
          mode="inline"
          selectedKeys={getSelectedKeys()}
          items={menuItems}
          className="sidebar-menu"
        />
      </Sider>
      <Layout>
        <Header style={{ padding: '0 24px', background: colorBgContainer, display: 'flex', alignItems: 'center' }}>
          <div style={{ fontSize: 16, fontWeight: 500 }}>
            {location.pathname === '/reports/new' && '报销申请'}
            {location.pathname === '/reports/my' && '我的报销'}
            {location.pathname.startsWith('/reports/detail/') && '报销详情'}
            {location.pathname === '/review' && '财务审核工作台'}
            {location.pathname === '/admin' && '管理后台'}
          </div>
        </Header>
        <Content className="site-layout-content">
          <Routes>
            <Route path="/" element={<Navigate to="/reports/new" replace />} />
            <Route path="/reports/new" element={<ExpenseReportForm />} />
            <Route path="/reports/edit/:id" element={<ExpenseReportForm isEdit />} />
            <Route path="/reports/my" element={<MyReports />} />
            <Route path="/reports/detail/:id" element={<MyReports showDetail />} />
            <Route path="/review" element={<ReviewWorkbench />} />
            <Route path="/admin" element={<AdminPanel />} />
          </Routes>
        </Content>
      </Layout>
    </Layout>
  );
};

export default App;
