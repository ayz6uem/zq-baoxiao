import React, { useState, useEffect } from 'react';
import {
  Table,
  Card,
  Button,
  Space,
  Modal,
  Form,
  Input,
  InputNumber,
  Tag,
  Tabs,
  Row,
  Col,
  Statistic,
  Descriptions,
  Divider,
  Timeline,
  Typography,
  message,
  Checkbox,
  Tooltip,
  Popconfirm,
} from 'antd';
import {
  CheckCircleOutlined,
  CloseCircleOutlined,
  FileTextOutlined,
  EyeOutlined,
  ScanOutlined,
  DollarOutlined,
  ReloadOutlined,
} from '@ant-design/icons';
import dayjs from 'dayjs';
import { reportApi, attachmentApi, paymentApi } from '../api';
import {
  ExpenseReport,
  ExpenseStatus,
  ReportDetailResponse,
  ExpenseAttachment,
  AttachmentStatus,
} from '../types';

const { Title, Text } = Typography;
const { TextArea } = Input;

const ReviewWorkbench: React.FC = () => {
  const [loading, setLoading] = useState(false);
  const [reports, setReports] = useState<ExpenseReport[]>([]);
  const [selectedRowKeys, setSelectedRowKeys] = useState<React.Key[]>([]);
  const [detailModalVisible, setDetailModalVisible] = useState(false);
  const [currentDetail, setCurrentDetail] = useState<ReportDetailResponse | null>(null);
  const [approveModalVisible, setApproveModalVisible] = useState(false);
  const [rejectModalVisible, setRejectModalVisible] = useState(false);
  const [paymentModalVisible, setPaymentModalVisible] = useState(false);
  const [approveForm] = Form.useForm();
  const [rejectForm] = Form.useForm();
  const [paymentForm] = Form.useForm();

  useEffect(() => {
    loadPendingReviews();
  }, []);

  const loadPendingReviews = async () => {
    try {
      setLoading(true);
      const res = await reportApi.getPendingReviews();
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
      const res = await reportApi.getDetail(rid);
      if (res.success) {
        setCurrentDetail(res.data);
        setDetailModalVisible(true);
      }
    } catch (error) {
      message.error('加载详情失败');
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

  const handleBatchApprove = async () => {
    if (selectedRowKeys.length === 0) {
      message.warning('请至少选择一条记录');
      return;
    }
    try {
      const ids = selectedRowKeys.map(k => Number(k));
      await reportApi.batchApprove(ids, 1);
      message.success('批量审核通过成功');
      setSelectedRowKeys([]);
      loadPendingReviews();
    } catch (error: any) {
      message.error(error.message || '批量审核失败');
    }
  };

  const handleApprove = async () => {
    try {
      const values = await approveForm.validateFields();
      if (!currentDetail) return;
      
      await reportApi.approve(currentDetail.report.id, {
        approverId: 1,
        comment: values.comment,
      });
      message.success('审核通过');
      setApproveModalVisible(false);
      setDetailModalVisible(false);
      loadPendingReviews();
    } catch (error: any) {
      message.error(error.message || '审核失败');
    }
  };

  const handleReject = async () => {
    try {
      const values = await rejectForm.validateFields();
      if (!currentDetail) return;
      
      await reportApi.reject(currentDetail.report.id, {
        approverId: 1,
        comment: values.comment,
      });
      message.success('已驳回');
      setRejectModalVisible(false);
      setDetailModalVisible(false);
      loadPendingReviews();
    } catch (error: any) {
      message.error(error.message || '操作失败');
    }
  };

  const handleVerifyAttachment = async (attachment: ExpenseAttachment, verifiedAmount: number) => {
    try {
      await attachmentApi.verify(attachment.id, {
        verifiedAmount,
      });
      message.success('核定成功');
      if (currentDetail) {
        loadDetail(currentDetail.report.id);
      }
    } catch (error: any) {
      message.error(error.message || '核定失败');
    }
  };

  const handleOcr = async (attachment: ExpenseAttachment) => {
    try {
      const res = await attachmentApi.performOcr(attachment.id);
      if (res.success) {
        message.success('OCR 识别成功');
        if (currentDetail) {
          loadDetail(currentDetail.report.id);
        }
      }
    } catch (error: any) {
      message.error(error.message || 'OCR 识别失败');
    }
  };

  const handlePayment = async () => {
    try {
      const values = await paymentForm.validateFields();
      if (!currentDetail) return;
      
      await paymentApi.initiate(currentDetail.report.id, {
        amount: values.amount,
        paymentMethod: 'BANK_TRANSFER' as any,
        accountInfo: values.accountInfo,
      });
      
      await paymentApi.markPaid(currentDetail.report.id);
      
      message.success('打款完成');
      setPaymentModalVisible(false);
      setDetailModalVisible(false);
      loadPendingReviews();
    } catch (error: any) {
      message.error(error.message || '打款失败');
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
      sorter: (a: ExpenseReport, b: ExpenseReport) => (a.totalAmount || 0) - (b.totalAmount || 0),
    },
    {
      title: '状态',
      dataIndex: 'status',
      key: 'status',
      width: 100,
      render: (status: ExpenseStatus) => getStatusTag(status),
    },
    {
      title: '提交时间',
      dataIndex: 'submittedAt',
      key: 'submittedAt',
      width: 180,
      render: (time: string) => time ? dayjs(time).format('YYYY-MM-DD HH:mm:ss') : '-',
      sorter: (a: ExpenseReport, b: ExpenseReport) => {
        if (!a.submittedAt || !b.submittedAt) return 0;
        return dayjs(a.submittedAt).valueOf() - dayjs(b.submittedAt).valueOf();
      },
    },
    {
      title: '操作',
      key: 'action',
      width: 200,
      render: (_: any, record: ExpenseReport) => (
        <Space>
          <Button type="link" size="small" icon={<EyeOutlined />} onClick={() => loadDetail(record.id)}>
            审核
          </Button>
        </Space>
      ),
    },
  ];

  const rowSelection = {
    selectedRowKeys,
    onChange: (newSelectedRowKeys: React.Key[]) => {
      setSelectedRowKeys(newSelectedRowKeys);
    },
  };

  const tabItems = [
    {
      key: 'all',
      label: `待审核 (${reports.filter(r => r.status === ExpenseStatus.SUBMITTED || r.status === ExpenseStatus.UNDER_REVIEW).length})`,
      children: (
        <Table
          dataSource={reports}
          columns={columns}
          rowKey="id"
          loading={loading}
          rowSelection={rowSelection}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
  ];

  return (
    <div>
      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={6}>
          <Card>
            <Statistic
              title="待审核数量"
              value={reports.length}
              valueStyle={{ color: '#1890ff' }}
              prefix={<FileTextOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="总金额"
              value={reports.reduce((sum, r) => sum + (r.totalAmount || 0), 0).toFixed(2)}
              valueStyle={{ color: '#52c41a' }}
              prefix="¥"
              precision={2}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="最大金额"
              value={reports.length > 0 ? Math.max(...reports.map(r => r.totalAmount || 0)).toFixed(2) : '0.00'}
              valueStyle={{ color: '#ff4d4f' }}
              prefix="¥"
              precision={2}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Button
              type="primary"
              icon={<CheckCircleOutlined />}
              onClick={handleBatchApprove}
              disabled={selectedRowKeys.length === 0}
              style={{ width: '100%', marginTop: 8 }}
            >
              批量审核通过 ({selectedRowKeys.length})
            </Button>
            <Button
              icon={<ReloadOutlined />}
              onClick={loadPendingReviews}
              style={{ width: '100%', marginTop: 8 }}
            >
              刷新
            </Button>
          </Card>
        </Col>
      </Row>

      <Card>
        <Tabs items={tabItems} />
      </Card>

      <Modal
        title="审核详情"
        open={detailModalVisible}
        onCancel={() => setDetailModalVisible(false)}
        footer={[
          <Button key="back" onClick={() => setDetailModalVisible(false)}>
            关闭
          </Button>,
          currentDetail?.report.status === ExpenseStatus.APPROVED && (
            <Button
              key="payment"
              type="primary"
              icon={<DollarOutlined />}
              onClick={() => setPaymentModalVisible(true)}
            >
              打款
            </Button>
          ),
          currentDetail?.report.status !== ExpenseStatus.APPROVED && currentDetail?.report.status !== ExpenseStatus.REIMBURSED && (
            <Space>
              <Button
                key="reject"
                danger
                icon={<CloseCircleOutlined />}
                onClick={() => setRejectModalVisible(true)}
              >
                驳回
              </Button>
              <Button
                key="approve"
                type="primary"
                icon={<CheckCircleOutlined />}
                onClick={() => setApproveModalVisible(true)}
              >
                通过
              </Button>
            </Space>
          ),
        ]}
        width={1000}
        className="report-detail-modal"
      >
        {currentDetail && (
          <>
            <Descriptions bordered column={3} size="small">
              <Descriptions.Item label="标题" span={2}>{currentDetail.report.title}</Descriptions.Item>
              <Descriptions.Item label="状态">{getStatusTag(currentDetail.report.status)}</Descriptions.Item>
              <Descriptions.Item label="总金额">
                <Text strong style={{ fontSize: 18 }}>¥{currentDetail.report.totalAmount?.toFixed(2)}</Text>
              </Descriptions.Item>
              <Descriptions.Item label="出差目的" span={2}>{currentDetail.report.tripPurpose || '-'}</Descriptions.Item>
            </Descriptions>

            <Divider />
            <Title level={5}>行程明细</Title>
            <Table
              dataSource={currentDetail.segments}
              rowKey="id"
              pagination={false}
              size="small"
              columns={[
                { title: '出发', dataIndex: 'departureCity', key: 'departureCity', width: 100 },
                { title: '到达', dataIndex: 'arrivalCity', key: 'arrivalCity', width: 100 },
                { title: '出发日期', dataIndex: 'departureDate', key: 'departureDate', width: 120 },
                { title: '返回日期', dataIndex: 'returnDate', key: 'returnDate', width: 120 },
                { title: '交通费', dataIndex: 'transportAmount', key: 'transportAmount', width: 100, render: (v: number) => `¥${v?.toFixed(2)}` },
                { title: '住宿费', dataIndex: 'accommodationAmount', key: 'accommodationAmount', width: 100, render: (v: number) => `¥${v?.toFixed(2)}` },
                { title: '餐饮费', dataIndex: 'mealAmount', key: 'mealAmount', width: 100, render: (v: number) => `¥${v?.toFixed(2)}` },
                { title: '其他', dataIndex: 'otherAmount', key: 'otherAmount', width: 100, render: (v: number) => `¥${v?.toFixed(2)}` },
              ]}
            />

            <Divider />
            <Title level={5}>附件列表（可核定金额）</Title>
            <Table
              dataSource={currentDetail.attachments}
              rowKey="id"
              pagination={false}
              size="small"
              columns={[
                { title: '文件名', dataIndex: 'fileName', key: 'fileName' },
                {
                  title: 'OCR 金额',
                  dataIndex: 'ocrAmount',
                  key: 'ocrAmount',
                  render: (v: number, record: ExpenseAttachment) => (
                    <Space>
                      <Text>{v ? `¥${v.toFixed(2)}` : '-'}</Text>
                      {!v && (
                        <Button type="link" size="small" icon={<ScanOutlined />} onClick={() => handleOcr(record)}>
                          OCR
                        </Button>
                      )}
                    </Space>
                  ),
                },
                {
                  title: '核定金额',
                  key: 'verifiedAmount',
                  render: (_: any, record: ExpenseAttachment) => (
                    <Space>
                      <InputNumber
                        defaultValue={record.verifiedAmount || record.ocrAmount || 0}
                        min={0}
                        precision={2}
                        style={{ width: 120 }}
                        onPressEnter={(e) => {
                          handleVerifyAttachment(record, parseFloat((e.target as HTMLInputElement).value));
                        }}
                      />
                    </Space>
                  ),
                },
                {
                  title: '状态',
                  dataIndex: 'status',
                  key: 'status',
                  render: (status: AttachmentStatus) => {
                    const colorMap: Record<AttachmentStatus, string> = {
                      [AttachmentStatus.PENDING]: 'orange',
                      [AttachmentStatus.VERIFIED]: 'green',
                      [AttachmentStatus.REJECTED]: 'red',
                    };
                    return <Tag color={colorMap[status] || 'default'}>{status}</Tag>;
                  },
                },
              ]}
            />

            <Divider />
            <Title level={5}>审批记录</Title>
            <Timeline>
              {currentDetail.approvalRecords?.map(record => (
                <Timeline.Item key={record.id}>
                  <Space direction="vertical" size={0}>
                    <Tag>{record.action === 'APPROVE' ? '通过' : record.action === 'REJECT' ? '驳回' : '退回'}</Tag>
                    {record.comment && <Text>{record.comment}</Text>}
                    <Text type="secondary" style={{ fontSize: 12 }}>
                      {dayjs(record.actedAt).format('YYYY-MM-DD HH:mm:ss')}
                    </Text>
                  </Space>
                </Timeline.Item>
              ))}
            </Timeline>
          </>
        )}
      </Modal>

      <Modal
        title="审核通过"
        open={approveModalVisible}
        onCancel={() => setApproveModalVisible(false)}
        onOk={handleApprove}
        okText="确认通过"
        cancelText="取消"
      >
        <Form form={approveForm} layout="vertical">
          <Form.Item label="审批意见" name="comment">
            <TextArea rows={3} placeholder="请输入审批意见（可选）" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="审批驳回"
        open={rejectModalVisible}
        onCancel={() => setRejectModalVisible(false)}
        onOk={handleReject}
        okText="确认驳回"
        cancelText="取消"
        okButtonProps={{ danger: true }}
      >
        <Form form={rejectForm} layout="vertical">
          <Form.Item label="驳回原因" name="comment" rules={[{ required: true, message: '请输入驳回原因' }]}>
            <TextArea rows={3} placeholder="请输入驳回原因" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="打款确认"
        open={paymentModalVisible}
        onCancel={() => setPaymentModalVisible(false)}
        onOk={handlePayment}
        okText="确认打款"
        cancelText="取消"
      >
        <Form form={paymentForm} layout="vertical">
          <Form.Item label="打款金额" name="amount" initialValue={currentDetail?.report.totalAmount}>
            <InputNumber style={{ width: '100%' }} min={0} precision={2} prefix="¥" />
          </Form.Item>
          <Form.Item label="银行账户信息" name="accountInfo">
            <TextArea rows={3} placeholder="请输入银行账户信息" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default ReviewWorkbench;
