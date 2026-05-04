import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Table,
  Card,
  Tabs,
  Tag,
  Button,
  Space,
  Modal,
  Descriptions,
  Timeline,
  Typography,
  Divider,
  message,
  Popconfirm,
  Statistic,
  Row,
  Col,
} from 'antd';
import {
  EyeOutlined,
  EditOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  ClockCircleOutlined,
  FileTextOutlined,
} from '@ant-design/icons';
import dayjs from 'dayjs';
import { reportApi, approvalApi } from '../api';
import {
  ExpenseReport,
  ExpenseStatus,
  ReportDetailResponse,
  ApprovalRecord,
  ApprovalAction,
} from '../types';

const { Title, Text } = Typography;

interface MyReportsProps {
  showDetail?: boolean;
}

const MyReports: React.FC<MyReportsProps> = ({ showDetail = false }) => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const [reports, setReports] = useState<ExpenseReport[]>([]);
  const [detailModalVisible, setDetailModalVisible] = useState(false);
  const [currentDetail, setCurrentDetail] = useState<ReportDetailResponse | null>(null);

  useEffect(() => {
    if (showDetail && id) {
      loadDetail(parseInt(id));
    } else {
      loadReports();
    }
  }, [showDetail, id]);

  const loadReports = async () => {
    try {
      setLoading(true);
      const res = await reportApi.getMyReports(1);
      if (res.success) {
        setReports(res.data || []);
      }
    } catch (error) {
      message.error('加载数据失败');
    } finally {
      setLoading(false);
    }
  };

  const loadDetail = async (rid: number) => {
    try {
      setLoading(true);
      const res = await reportApi.getDetail(rid);
      if (res.success) {
        setCurrentDetail(res.data);
        setDetailModalVisible(true);
      }
    } catch (error) {
      message.error('加载详情失败');
    } finally {
      setLoading(false);
    }
  };

  const getStatusTag = (status: ExpenseStatus) => {
    const statusMap: Record<ExpenseStatus, { color: string; text: string }> = {
      [ExpenseStatus.DRAFT]: { color: 'default', text: '草稿' },
      [ExpenseStatus.SUBMITTED]: { color: 'blue', text: '已提交' },
      [ExpenseStatus.UNDER_REVIEW]: { color: 'processing', text: '审核中' },
      [ExpenseStatus.APPROVED]: { color: 'success', text: '已通过' },
      [ExpenseStatus.REJECTED]: { color: 'error', text: '已驳回' },
      [ExpenseStatus.REIMBURSED]: { color: 'green', text: '已打款' },
    };
    const info = statusMap[status];
    return <Tag color={info.color}>{info.text}</Tag>;
  };

  const handleEdit = (report: ExpenseReport) => {
    if (report.status === ExpenseStatus.DRAFT || report.status === ExpenseStatus.REJECTED) {
      navigate(`/reports/edit/${report.id}`);
    } else {
      message.warning('只有草稿和已驳回状态可以编辑');
    }
  };

  const columns = [
    {
      title: 'ID',
      dataIndex: 'id',
      key: 'id',
      width: 80,
    },
    {
      title: '标题',
      dataIndex: 'title',
      key: 'title',
      ellipsis: true,
    },
    {
      title: '总金额',
      dataIndex: 'totalAmount',
      key: 'totalAmount',
      width: 120,
      render: (value: number) => <Text strong>¥{value?.toFixed(2) || '0.00'}</Text>,
    },
    {
      title: '状态',
      dataIndex: 'status',
      key: 'status',
      width: 100,
      render: (status: ExpenseStatus) => getStatusTag(status),
    },
    {
      title: '创建时间',
      dataIndex: 'createdAt',
      key: 'createdAt',
      width: 180,
      render: (time: string) => time && dayjs(time).format('YYYY-MM-DD HH:mm:ss'),
    },
    {
      title: '提交时间',
      dataIndex: 'submittedAt',
      key: 'submittedAt',
      width: 180,
      render: (time: string) => time ? dayjs(time).format('YYYY-MM-DD HH:mm:ss') : '-',
    },
    {
      title: '操作',
      key: 'action',
      width: 180,
      render: (_: any, record: ExpenseReport) => (
        <Space>
          <Button type="link" size="small" icon={<EyeOutlined />} onClick={() => loadDetail(record.id)}>
            查看
          </Button>
          {(record.status === ExpenseStatus.DRAFT || record.status === ExpenseStatus.REJECTED) && (
            <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>
              编辑
            </Button>
          )}
        </Space>
      ),
    },
  ];

  const tabItems = [
    {
      key: 'all',
      label: '全部',
      children: (
        <Table
          dataSource={reports}
          columns={columns}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
    {
      key: ExpenseStatus.DRAFT,
      label: (
        <Space>
          <ClockCircleOutlined /> 草稿
        </Space>
      ),
      children: (
        <Table
          dataSource={reports.filter(r => r.status === ExpenseStatus.DRAFT)}
          columns={columns}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
    {
      key: 'pending',
      label: (
        <Space>
          <ClockCircleOutlined /> 审批中
        </Space>
      ),
      children: (
        <Table
          dataSource={reports.filter(r => r.status === ExpenseStatus.SUBMITTED || r.status === ExpenseStatus.UNDER_REVIEW)}
          columns={columns}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
    {
      key: ExpenseStatus.APPROVED,
      label: (
        <Space>
          <CheckCircleOutlined /> 已通过
        </Space>
      ),
      children: (
        <Table
          dataSource={reports.filter(r => r.status === ExpenseStatus.APPROVED)}
          columns={columns}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
    {
      key: ExpenseStatus.REJECTED,
      label: (
        <Space>
          <CloseCircleOutlined /> 已驳回
        </Space>
      ),
      children: (
        <Table
          dataSource={reports.filter(r => r.status === ExpenseStatus.REJECTED)}
          columns={columns}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
    {
      key: ExpenseStatus.REIMBURSED,
      label: (
        <Space>
          <CheckCircleOutlined /> 已打款
        </Space>
      ),
      children: (
        <Table
          dataSource={reports.filter(r => r.status === ExpenseStatus.REIMBURSED)}
          columns={columns}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
  ];

  const renderApprovalTimeline = (records: ApprovalRecord[]) => {
    if (!records || records.length === 0) {
      return <Text type="secondary">暂无审批记录</Text>;
    }

    const actionMap: Record<ApprovalAction, { color: string; text: string; icon: React.ReactNode }> = {
      [ApprovalAction.APPROVE]: { color: 'green', text: '审批通过', icon: <CheckCircleOutlined /> },
      [ApprovalAction.REJECT]: { color: 'red', text: '审批驳回', icon: <CloseCircleOutlined /> },
      [ApprovalAction.RETURN]: { color: 'orange', text: '退回修改', icon: <FileTextOutlined /> },
    };

    return (
      <Timeline className="approval-timeline">
        {records.map(record => {
          const actionInfo = record.action ? actionMap[record.action] : actionMap[ApprovalAction.APPROVE];
          return (
            <Timeline.Item
              key={record.id}
              color={actionInfo.color}
              dot={actionInfo.icon}
            >
              <Space direction="vertical" size={0}>
                <Tag color={actionInfo.color}>{actionInfo.text}</Tag>
                {record.comment && <Text>{record.comment}</Text>}
                <Text type="secondary" style={{ fontSize: 12 }}>
                  {dayjs(record.actedAt).format('YYYY-MM-DD HH:mm:ss')}
                </Text>
              </Space>
            </Timeline.Item>
          );
        })}
      </Timeline>
    );
  };

  if (showDetail && currentDetail) {
    return (
      <Card>
        <Button onClick={() => navigate('/reports/my')} style={{ marginBottom: 16 }}>
          返回列表
        </Button>
        
        <Title level={4}>报销详情 - {currentDetail.report.title}</Title>
        
        <Descriptions bordered column={2}>
          <Descriptions.Item label="状态">{getStatusTag(currentDetail.report.status)}</Descriptions.Item>
          <Descriptions.Item label="总金额">
            <Text strong>¥{currentDetail.report.totalAmount?.toFixed(2) || '0.00'}</Text>
          </Descriptions.Item>
          <Descriptions.Item label="出差目的">{currentDetail.report.tripPurpose || '-'}</Descriptions.Item>
          <Descriptions.Item label="创建时间">
            {dayjs(currentDetail.report.createdAt).format('YYYY-MM-DD HH:mm:ss')}
          </Descriptions.Item>
        </Descriptions>

        <Divider />

        <Title level={5}>行程明细</Title>
        {currentDetail.segments && currentDetail.segments.length > 0 ? (
          <Table
            dataSource={currentDetail.segments}
            rowKey="id"
            pagination={false}
            columns={[
              { title: '出发城市', dataIndex: 'departureCity', key: 'departureCity' },
              { title: '到达城市', dataIndex: 'arrivalCity', key: 'arrivalCity' },
              { title: '出发日期', dataIndex: 'departureDate', key: 'departureDate' },
              { title: '返回日期', dataIndex: 'returnDate', key: 'returnDate' },
              { 
                title: '交通费', 
                dataIndex: 'transportAmount', 
                key: 'transportAmount',
                render: (v: number) => `¥${v?.toFixed(2) || '0.00'}`
              },
              { 
                title: '住宿费', 
                dataIndex: 'accommodationAmount', 
                key: 'accommodationAmount',
                render: (v: number) => `¥${v?.toFixed(2) || '0.00'}`
              },
              { 
                title: '餐饮费', 
                dataIndex: 'mealAmount', 
                key: 'mealAmount',
                render: (v: number) => `¥${v?.toFixed(2) || '0.00'}`
              },
              { 
                title: '其他', 
                dataIndex: 'otherAmount', 
                key: 'otherAmount',
                render: (v: number) => `¥${v?.toFixed(2) || '0.00'}`
              },
            ]}
          />
        ) : (
          <Text type="secondary">暂无行程明细</Text>
        )}

        <Divider />

        <Title level={5}>附件列表</Title>
        {currentDetail.attachments && currentDetail.attachments.length > 0 ? (
          <Table
            dataSource={currentDetail.attachments}
            rowKey="id"
            pagination={false}
            columns={[
              { title: '文件名', dataIndex: 'fileName', key: 'fileName' },
              { 
                title: 'OCR 金额', 
                dataIndex: 'ocrAmount', 
                key: 'ocrAmount',
                render: (v: number) => v ? `¥${v.toFixed(2)}` : '-'
              },
              { 
                title: '核定金额', 
                dataIndex: 'verifiedAmount', 
                key: 'verifiedAmount',
                render: (v: number) => v ? `¥${v.toFixed(2)}` : '-'
              },
              { 
                title: '状态', 
                dataIndex: 'status', 
                key: 'status',
                render: (status: string) => {
                  const colorMap: Record<string, string> = {
                    PENDING: 'orange',
                    VERIFIED: 'green',
                    REJECTED: 'red',
                  };
                  return <Tag color={colorMap[status] || 'default'}>{status}</Tag>;
                }
              },
            ]}
          />
        ) : (
          <Text type="secondary">暂无附件</Text>
        )}

        <Divider />

        <Title level={5}>审批记录</Title>
        {renderApprovalTimeline(currentDetail.approvalRecords || [])}

        {currentDetail.paymentRecord && (
          <>
            <Divider />
            <Title level={5}>打款记录</Title>
            <Descriptions bordered column={2}>
              <Descriptions.Item label="打款金额">
                <Text strong>¥{currentDetail.paymentRecord.amount?.toFixed(2) || '0.00'}</Text>
              </Descriptions.Item>
              <Descriptions.Item label="状态">
                <Tag color={currentDetail.paymentRecord.status === 'PAID' ? 'green' : 'orange'}>
                  {currentDetail.paymentRecord.status === 'PAID' ? '已打款' : '待打款'}
                </Tag>
              </Descriptions.Item>
              <Descriptions.Item label="打款方式">银行转账</Descriptions.Item>
              <Descriptions.Item label="打款时间">
                {currentDetail.paymentRecord.paidAt 
                  ? dayjs(currentDetail.paymentRecord.paidAt).format('YYYY-MM-DD HH:mm:ss')
                  : '-'}
              </Descriptions.Item>
            </Descriptions>
          </>
        )}
      </Card>
    );
  }

  return (
    <div>
      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={6}>
          <Card>
            <Statistic
              title="待审批"
              value={reports.filter(r => r.status === ExpenseStatus.SUBMITTED || r.status === ExpenseStatus.UNDER_REVIEW).length}
              valueStyle={{ color: '#1890ff' }}
              prefix={<ClockCircleOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="已通过"
              value={reports.filter(r => r.status === ExpenseStatus.APPROVED).length}
              valueStyle={{ color: '#52c41a' }}
              prefix={<CheckCircleOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="已驳回"
              value={reports.filter(r => r.status === ExpenseStatus.REJECTED).length}
              valueStyle={{ color: '#ff4d4f' }}
              prefix={<CloseCircleOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="已打款"
              value={reports.filter(r => r.status === ExpenseStatus.REIMBURSED).length}
              valueStyle={{ color: '#722ed1' }}
              prefix={<CheckCircleOutlined />}
            />
          </Card>
        </Col>
      </Row>

      <Card>
        <Tabs items={tabItems} />
      </Card>

      <Modal
        title="报销详情"
        open={detailModalVisible}
        onCancel={() => setDetailModalVisible(false)}
        footer={null}
        width={900}
        className="report-detail-modal"
      >
        {currentDetail && (
          <>
            <Descriptions bordered column={2} size="small">
              <Descriptions.Item label="标题">{currentDetail.report.title}</Descriptions.Item>
              <Descriptions.Item label="状态">{getStatusTag(currentDetail.report.status)}</Descriptions.Item>
              <Descriptions.Item label="总金额">
                ¥{currentDetail.report.totalAmount?.toFixed(2) || '0.00'}
              </Descriptions.Item>
              <Descriptions.Item label="创建时间">
                {dayjs(currentDetail.report.createdAt).format('YYYY-MM-DD HH:mm')}
              </Descriptions.Item>
            </Descriptions>

            <Divider />
            <Title level={5}>审批时间线</Title>
            {renderApprovalTimeline(currentDetail.approvalRecords || [])}
          </>
        )}
      </Modal>
    </div>
  );
};

export default MyReports;
