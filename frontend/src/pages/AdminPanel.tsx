import React, { useState, useEffect } from 'react';
import {
  Card,
  Table,
  Button,
  Form,
  InputNumber,
  Select,
  Statistic,
  Row,
  Col,
  DatePicker,
  Modal,
  message,
  Tag,
  Tabs,
  Space,
  Typography,
  Divider,
} from 'antd';
import {
  SettingOutlined,
  BarChartOutlined,
  DownloadOutlined,
  EditOutlined,
  SaveOutlined,
} from '@ant-design/icons';
import { useQuery, useQueryClient, useMutation } from 'react-query';
import { policyApi, statsApi } from '../api';
import type { ReimbursementPolicy, StatsResponse, EmployeeLevel, TransportType } from '../types';
import dayjs from 'dayjs';
import type { Dayjs } from 'dayjs';

const { Title, Text } = Typography;
const { TabPane } = Tabs;
const { RangePicker } = DatePicker;

const employeeLevelMap: Record<string, string> = {
  STAFF: '普通员工',
  MANAGER: '经理',
  DIRECTOR: '总监',
  VP: '副总裁',
};

const transportTypeMap: Record<string, string> = {
  FLIGHT: '飞机',
  TRAIN: '火车',
  BUS: '大巴',
  TAXI: '出租车',
  SELF_DRIVE: '自驾',
};

const PolicyConfig: React.FC = () => {
  const queryClient = useQueryClient();
  const [editModalVisible, setEditModalVisible] = useState(false);
  const [editingPolicy, setEditingPolicy] = useState<ReimbursementPolicy | null>(null);
  const [form] = Form.useForm();

  const { data: policiesData, isLoading } = useQuery(
    ['policies'],
    () => policyApi.getAll(),
    {
      onError: (error: Error) => message.error('加载差旅标准失败: ' + error.message),
    }
  );

  const updateMutation = useMutation(
    (params: { id: number; data: Partial<ReimbursementPolicy> }) =>
      policyApi.update(params.id, params.data),
    {
      onSuccess: () => {
        message.success('差旅标准更新成功');
        setEditModalVisible(false);
        queryClient.invalidateQueries(['policies']);
      },
      onError: (error: Error) => message.error('更新失败: ' + error.message),
    }
  );

  const handleEdit = (policy: ReimbursementPolicy) => {
    setEditingPolicy(policy);
    form.setFieldsValue({
      maxDailyAccommodation: policy.maxDailyAccommodation,
      maxDailyMeal: policy.maxDailyMeal,
      maxTransportAmount: policy.maxTransportAmount,
      perKmAllowance: policy.perKmAllowance,
    });
    setEditModalVisible(true);
  };

  const handleSave = () => {
    form.validateFields().then((values) => {
      if (editingPolicy) {
        updateMutation.mutate({
          id: editingPolicy.id,
          data: values,
        });
      }
    });
  };

  const columns = [
    {
      title: '员工级别',
      dataIndex: 'employeeLevel',
      key: 'employeeLevel',
      width: 120,
      render: (level: string) => (
        <Tag color="blue">{employeeLevelMap[level] || level}</Tag>
      ),
    },
    {
      title: '交通类型',
      dataIndex: 'transportType',
      key: 'transportType',
      width: 120,
      render: (type: string) => (
        <Tag color="green">{transportTypeMap[type] || type}</Tag>
      ),
    },
    {
      title: '每日住宿上限 (元)',
      dataIndex: 'maxDailyAccommodation',
      key: 'maxDailyAccommodation',
      width: 150,
      render: (val: number) => <Text strong>¥{val?.toFixed(2) || '0.00'}</Text>,
    },
    {
      title: '每日餐饮上限 (元)',
      dataIndex: 'maxDailyMeal',
      key: 'maxDailyMeal',
      width: 140,
      render: (val: number) => <Text strong>¥{val?.toFixed(2) || '0.00'}</Text>,
    },
    {
      title: '交通费用上限 (元)',
      dataIndex: 'maxTransportAmount',
      key: 'maxTransportAmount',
      width: 140,
      render: (val: number) => <Text strong>¥{val?.toFixed(2) || '0.00'}</Text>,
    },
    {
      title: '自驾补贴 (元/公里)',
      dataIndex: 'perKmAllowance',
      key: 'perKmAllowance',
      width: 150,
      render: (val: number) => <Text strong>¥{val?.toFixed(2) || '0.00'}</Text>,
    },
    {
      title: '生效日期',
      dataIndex: 'effectiveDate',
      key: 'effectiveDate',
      width: 120,
      render: (date: string) => (date ? dayjs(date).format('YYYY-MM-DD') : '-'),
    },
    {
      title: '操作',
      key: 'action',
      width: 100,
      render: (_: any, record: ReimbursementPolicy) => (
        <Button
          type="link"
          icon={<EditOutlined />}
          onClick={() => handleEdit(record)}
        >
          编辑
        </Button>
      ),
    },
  ];

  return (
    <div>
      <Card
        title={
          <Space>
            <SettingOutlined />
            <span>差旅标准配置</span>
          </Space>
        }
        extra={<Text type="secondary">按员工级别 × 交通类型设置报销上限</Text>}
      >
        <Table
          columns={columns}
          dataSource={policiesData?.data || []}
          rowKey="id"
          loading={isLoading}
          bordered
          size="middle"
          pagination={false}
        />
      </Card>

      <Modal
        title="编辑差旅标准"
        open={editModalVisible}
        onCancel={() => setEditModalVisible(false)}
        onOk={handleSave}
        confirmLoading={updateMutation.isLoading}
        okText="保存"
        cancelText="取消"
        width={500}
      >
        {editingPolicy && (
          <Form form={form} layout="vertical">
            <Row gutter={16}>
              <Col span={12}>
                <Form.Item label="员工级别">
                  <Tag color="blue">{employeeLevelMap[editingPolicy.employeeLevel || '']}</Tag>
                </Form.Item>
              </Col>
              <Col span={12}>
                <Form.Item label="交通类型">
                  <Tag color="green">{transportTypeMap[editingPolicy.transportType || '']}</Tag>
                </Form.Item>
              </Col>
            </Row>
            <Divider />
            <Form.Item
              label="每日住宿上限 (元)"
              name="maxDailyAccommodation"
              rules={[{ required: true, message: '请输入住宿上限' }]}
            >
              <InputNumber
                min={0}
                precision={2}
                style={{ width: '100%' }}
                placeholder="例如: 300.00"
              />
            </Form.Item>
            <Form.Item
              label="每日餐饮上限 (元)"
              name="maxDailyMeal"
              rules={[{ required: true, message: '请输入餐饮上限' }]}
            >
              <InputNumber
                min={0}
                precision={2}
                style={{ width: '100%' }}
                placeholder="例如: 100.00"
              />
            </Form.Item>
            <Form.Item
              label="交通费用上限 (元)"
              name="maxTransportAmount"
              rules={[{ required: true, message: '请输入交通上限' }]}
            >
              <InputNumber
                min={0}
                precision={2}
                style={{ width: '100%' }}
                placeholder="例如: 1000.00"
              />
            </Form.Item>
            <Form.Item
              label="自驾补贴 (元/公里)"
              name="perKmAllowance"
              rules={[{ required: true, message: '请输入自驾补贴' }]}
            >
              <InputNumber
                min={0}
                precision={2}
                style={{ width: '100%' }}
                placeholder="例如: 1.50"
              />
            </Form.Item>
          </Form>
        )}
      </Modal>
    </div>
  );
};

const StatsOverview: React.FC = () => {
  const [dateRange, setDateRange] = useState<[Dayjs, Dayjs] | null>(null);

  const { data: statsData, isLoading, refetch } = useQuery(
    ['stats', dateRange],
    () => {
      if (dateRange) {
        return statsApi.getByPeriod(
          dateRange[0].format('YYYY-MM-DD'),
          dateRange[1].format('YYYY-MM-DD')
        );
      }
      return statsApi.getMonthly();
    },
    {
      onError: (error: Error) => message.error('加载统计数据失败: ' + error.message),
    }
  );

  const stats: StatsResponse = statsData?.data || {
    monthlyTotal: 0,
    totalReports: 0,
    averagePerEmployee: 0,
    departmentBreakdown: {},
    exceedRate: 0,
  };

  const handleExport = () => {
    statsApi
      .exportExcel(
        dateRange?.[0]?.format('YYYY-MM-DD'),
        dateRange?.[1]?.format('YYYY-MM-DD')
      )
      .then((response) => {
        const url = window.URL.createObjectURL(new Blob([response.data]));
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute(
          'download',
          `报销统计_${dayjs().format('YYYYMMDD')}.xlsx`
        );
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        message.success('导出成功');
      })
      .catch((error) => {
        message.error('导出失败: ' + error.message);
      });
  };

  const departmentData = Object.entries(stats.departmentBreakdown || {}).map(
    ([name, amount]) => ({
      name: name === '1' ? '技术部' : name === '2' ? '市场部' : name === '3' ? '财务部' : `部门${name}`,
      amount,
    })
  );

  return (
    <div>
      <Card
        title={
          <Space>
            <BarChartOutlined />
            <span>报销统计</span>
          </Space>
        }
        extra={
          <Space>
            <RangePicker
              value={dateRange}
              onChange={(dates) => setDateRange(dates as [Dayjs, Dayjs] | null)}
              style={{ width: 240 }}
            />
            <Button onClick={() => refetch()} type="primary">
              查询
            </Button>
            <Button icon={<DownloadOutlined />} onClick={handleExport}>
              导出 Excel
            </Button>
          </Space>
        }
      >
        <Row gutter={[24, 24]}>
          <Col xs={24} sm={12} md={6}>
            <Card loading={isLoading}>
              <Statistic
                title="月度报销总额"
                value={stats.monthlyTotal}
                precision={2}
                prefix="¥"
                valueStyle={{ color: '#3f8600' }}
              />
            </Card>
          </Col>
          <Col xs={24} sm={12} md={6}>
            <Card loading={isLoading}>
              <Statistic
                title="报销单数量"
                value={stats.totalReports}
                valueStyle={{ color: '#1890ff' }}
              />
            </Card>
          </Col>
          <Col xs={24} sm={12} md={6}>
            <Card loading={isLoading}>
              <Statistic
                title="人均报销金额"
                value={stats.averagePerEmployee}
                precision={2}
                prefix="¥"
                valueStyle={{ color: '#722ed1' }}
              />
            </Card>
          </Col>
          <Col xs={24} sm={12} md={6}>
            <Card loading={isLoading}>
              <Statistic
                title="超标率"
                value={stats.exceedRate}
                precision={2}
                suffix="%"
                valueStyle={{ color: stats.exceedRate > 10 ? '#cf1322' : '#faad14' }}
              />
            </Card>
          </Col>
        </Row>

        <Divider />

        <Title level={5}>各部门报销占比</Title>
        {departmentData.length > 0 ? (
          <Table
            dataSource={departmentData}
            rowKey="name"
            pagination={false}
            size="small"
          >
            <Table.Column title="部门" dataIndex="name" key="name" />
            <Table.Column
              title="报销金额"
              dataIndex="amount"
              key="amount"
              render={(val: number) => <Text strong>¥{val?.toFixed(2) || '0.00'}</Text>}
            />
            <Table.Column
              title="占比"
              key="percentage"
              render={(_: any, record: { amount: number }) => {
                const total = departmentData.reduce((sum, d) => sum + d.amount, 0);
                const pct = total > 0 ? (record.amount / total) * 100 : 0;
                return (
                  <Space>
                    <div
                      style={{
                        width: 100,
                        height: 8,
                        background: '#f0f0f0',
                        borderRadius: 4,
                        overflow: 'hidden',
                      }}
                    >
                      <div
                        style={{
                          width: `${Math.min(pct, 100)}%`,
                          height: '100%',
                          background: '#1890ff',
                        }}
                      />
                    </div>
                    <Text type="secondary">{pct.toFixed(1)}%</Text>
                  </Space>
                );
              }}
            />
          </Table>
        ) : (
          <Text type="secondary">暂无部门数据</Text>
        )}
      </Card>
    </div>
  );
};

const AdminPanel: React.FC = () => {
  return (
    <div style={{ padding: 24 }}>
      <Card>
        <Tabs defaultActiveKey="policy">
          <TabPane
            tab={
              <span>
                <SettingOutlined />
                差旅标准配置
              </span>
            }
            key="policy"
          >
            <PolicyConfig />
          </TabPane>
          <TabPane
            tab={
              <span>
                <BarChartOutlined />
                报销统计
              </span>
            }
            key="stats"
          >
            <StatsOverview />
          </TabPane>
        </Tabs>
      </Card>
    </div>
  );
};

export default AdminPanel;
