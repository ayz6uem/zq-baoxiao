import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Form,
  Input,
  Select,
  DatePicker,
  InputNumber,
  Button,
  Card,
  Row,
  Col,
  Divider,
  message,
  Upload,
  Space,
  Tag,
  Typography,
  Modal,
  Table,
} from 'antd';
import {
  PlusOutlined,
  DeleteOutlined,
  UploadOutlined,
  ScanOutlined,
  SaveOutlined,
  SendOutlined,
  FileImageOutlined,
} from '@ant-design/icons';
import type { UploadProps } from 'antd';
import dayjs from 'dayjs';
import { reportApi, attachmentApi, policyApi } from '../api';
import {
  TripSegmentRequest,
  TransportType,
  EmployeeLevel,
  ReimbursementPolicy,
  ExpenseAttachment,
  FileType,
} from '../types';

const { Title, Text } = Typography;
const { TextArea } = Input;

interface ExpenseReportFormProps {
  isEdit?: boolean;
}

const ExpenseReportForm: React.FC<ExpenseReportFormProps> = ({ isEdit = false }) => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [form] = Form.useForm();
  const [segments, setSegments] = useState<TripSegmentRequest[]>([{}]);
  const [attachments, setAttachments] = useState<ExpenseAttachment[]>([]);
  const [policies, setPolicies] = useState<ReimbursementPolicy[]>([]);
  const [loading, setLoading] = useState(false);
  const [policiesLoading, setPoliciesLoading] = useState(false);
  const [policyModalVisible, setPolicyModalVisible] = useState(false);
  const [reportId, setReportId] = useState<number | null>(null);
  const [currentEmployeeLevel] = useState<EmployeeLevel>(EmployeeLevel.STAFF);

  const transportTypeOptions = [
    { label: '飞机', value: TransportType.FLIGHT },
    { label: '火车', value: TransportType.TRAIN },
    { label: '大巴', value: TransportType.BUS },
    { label: '打车', value: TransportType.TAXI },
    { label: '自驾', value: TransportType.SELF_DRIVE },
  ];

  useEffect(() => {
    loadPolicies();
    if (isEdit && id) {
      loadReport(parseInt(id));
    }
  }, [isEdit, id]);

  const loadPolicies = async () => {
    try {
      setPoliciesLoading(true);
      const res = await policyApi.getByLevel(currentEmployeeLevel);
      if (res.success) {
        setPolicies(res.data);
      }
    } catch (error) {
      console.error('加载政策失败:', error);
    } finally {
      setPoliciesLoading(false);
    }
  };

  const loadReport = async (rid: number) => {
    try {
      setLoading(true);
      setReportId(rid);
      const res = await reportApi.getDetail(rid);
      if (res.success) {
        const { report, segments: segs, attachments: atts } = res.data;
        form.setFieldsValue({
          title: report.title,
          tripPurpose: report.tripPurpose,
        });
        if (segs && segs.length > 0) {
          setSegments(segs.map(s => ({
            ...s,
            departureDate: s.departureDate ? dayjs(s.departureDate) : undefined,
            returnDate: s.returnDate ? dayjs(s.returnDate) : undefined,
          })));
        }
        if (atts) {
          setAttachments(atts);
        }
      }
    } catch (error) {
      message.error('加载报销单失败');
    } finally {
      setLoading(false);
    }
  };

  const addSegment = () => {
    setSegments([...segments, {}]);
  };

  const removeSegment = (index: number) => {
    if (segments.length > 1) {
      const newSegments = [...segments];
      newSegments.splice(index, 1);
      setSegments(newSegments);
    }
  };

  const updateSegment = (index: number, field: string, value: any) => {
    const newSegments = [...segments];
    newSegments[index] = { ...newSegments[index], [field]: value };
    setSegments(newSegments);
  };

  const calculateSegmentTotal = (segment: TripSegmentRequest) => {
    const transport = segment.transportAmount || 0;
    const accommodation = segment.accommodationAmount || 0;
    const meal = segment.mealAmount || 0;
    const other = segment.otherAmount || 0;
    return transport + accommodation + meal + other;
  };

  const calculateTotalAmount = () => {
    return segments.reduce((total, segment) => total + calculateSegmentTotal(segment), 0);
  };

  const checkExceed = (segment: TripSegmentRequest, field: string, value: number) => {
    if (!segment.transportType) return false;
    const policy = policies.find(p => p.transportType === segment.transportType);
    if (!policy) return false;

    if (field === 'transportAmount' && value > policy.maxTransportAmount) {
      return true;
    }
    if (field === 'accommodationAmount') {
      const days = getDays(segment);
      if (value > policy.maxDailyAccommodation * days) {
        return true;
      }
    }
    if (field === 'mealAmount') {
      const days = getDays(segment);
      if (value > policy.maxDailyMeal * days) {
        return true;
      }
    }
    return false;
  };

  const getDays = (segment: TripSegmentRequest) => {
    let days = 1;
    if (segment.departureDate && segment.returnDate) {
      const start = dayjs(segment.departureDate);
      const end = dayjs(segment.returnDate);
      days = end.diff(start, 'day') + 1;
    }
    return Math.max(1, days);
  };

  const uploadProps: UploadProps = {
    name: 'file',
    multiple: true,
    showUploadList: false,
    customRequest: async ({ file, onSuccess, onError }) => {
      if (!reportId) {
        message.warning('请先保存草稿后再上传附件');
        onError?.(new Error('请先保存草稿'));
        return;
      }
      try {
        const res = await attachmentApi.upload(reportId, undefined, undefined, file as File);
        if (res.success) {
          setAttachments([...attachments, res.data]);
          message.success('上传成功');
          onSuccess?.({ status: 'success' });
        }
      } catch (error: any) {
        message.error(error.message || '上传失败');
        onError?.(error);
      }
    },
  };

  const handleOcr = async (attachment: ExpenseAttachment) => {
    try {
      const res = await attachmentApi.performOcr(attachment.id);
      if (res.success) {
        setAttachments(attachments.map(a => a.id === attachment.id ? res.data : a));
        message.success('OCR 识别完成');
      }
    } catch (error: any) {
      message.error(error.message || 'OCR 识别失败');
    }
  };

  const handleSave = async (asDraft: boolean = true) => {
    try {
      const values = await form.validateFields();
      setLoading(true);

      const requestData = {
        title: values.title,
        applicantId: 1,
        departmentId: 1,
        tripPurpose: values.tripPurpose,
        segments: segments.map(s => ({
          ...s,
          departureDate: s.departureDate ? dayjs(s.departureDate).format('YYYY-MM-DD') : undefined,
          returnDate: s.returnDate ? dayjs(s.returnDate).format('YYYY-MM-DD') : undefined,
        })),
      };

      let result;
      if (isEdit && reportId) {
        result = await reportApi.update(reportId, {
          title: requestData.title,
          tripPurpose: requestData.tripPurpose,
          segments: requestData.segments,
        });
      } else {
        result = await reportApi.create(requestData);
      }

      if (result.success) {
        setReportId(result.data.id);
        if (asDraft) {
          message.success('保存草稿成功');
        } else {
          try {
            const submitResult = await reportApi.submit(result.data.id);
            if (submitResult.success) {
              message.success('提交成功');
              navigate('/reports/my');
            }
          } catch (error: any) {
            message.error(error.message || '提交失败，请检查必填项');
          }
        }
      }
    } catch (error: any) {
      console.error(error);
    } finally {
      setLoading(false);
    }
  };

  const attachmentColumns = [
    {
      title: '文件名',
      dataIndex: 'fileName',
      key: 'fileName',
    },
    {
      title: '文件类型',
      dataIndex: 'fileType',
      key: 'fileType',
      render: (type: FileType) => {
        const typeMap: Record<FileType, string> = {
          [FileType.RECEIPT]: '收据',
          [FileType.TICKET]: '票据',
          [FileType.INVOICE]: '发票',
          [FileType.OTHER]: '其他',
        };
        return typeMap[type] || type;
      },
    },
    {
      title: 'OCR 识别金额',
      dataIndex: 'ocrAmount',
      key: 'ocrAmount',
      render: (amount: number) => amount ? `¥${amount.toFixed(2)}` : '-',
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
        return <Tag color={colorMap[status] || 'default'}>{status === 'PENDING' ? '待审核' : status === 'VERIFIED' ? '已审核' : '已驳回'}</Tag>;
      },
    },
    {
      title: '操作',
      key: 'action',
      render: (_: any, record: ExpenseAttachment) => (
        <Space>
          {!record.ocrAmount && (
            <Button type="link" size="small" icon={<ScanOutlined />} onClick={() => handleOcr(record)}>
              OCR 识别
            </Button>
          )}
        </Space>
      ),
    },
  ];

  return (
    <div>
      <Form form={form} layout="vertical">
        <Card title="基本信息">
          <Row gutter={24}>
            <Col span={12}>
              <Form.Item
                name="title"
                label="报销标题"
                rules={[{ required: true, message: '请输入报销标题' }]}
              >
                <Input placeholder="请输入报销标题" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item label="当前级别">
                <Select value={currentEmployeeLevel} disabled>
                  <Select.Option value={EmployeeLevel.STAFF}>员工</Select.Option>
                  <Select.Option value={EmployeeLevel.MANAGER}>经理</Select.Option>
                  <Select.Option value={EmployeeLevel.DIRECTOR}>总监</Select.Option>
                  <Select.Option value={EmployeeLevel.VP}>VP</Select.Option>
                </Select>
              </Form.Item>
            </Col>
          </Row>
          <Form.Item name="tripPurpose" label="出差目的">
            <TextArea rows={3} placeholder="请输入出差目的" />
          </Form.Item>
        </Card>

        <Divider />

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <Title level={4} style={{ margin: 0 }}>行程明细</Title>
          <Button type="primary" icon={<PlusOutlined />} onClick={addSegment}>
            添加行程
          </Button>
        </div>

        {segments.map((segment, index) => (
          <Card
            key={index}
            className="trip-segment-card"
            title={
              <div className="segment-header" style={{ marginBottom: 0, paddingBottom: 0, borderBottom: 'none' }}>
                <span>行程 {index + 1}</span>
                {segments.length > 1 && (
                  <Button
                    type="text"
                    danger
                    icon={<DeleteOutlined />}
                    onClick={() => removeSegment(index)}
                  />
                )}
              </div>
            }
          >
            <Row gutter={16}>
              <Col span={6}>
                <Form.Item label="出发城市" required>
                  <Input
                    placeholder="请输入出发城市"
                    value={segment.departureCity}
                    onChange={(e) => updateSegment(index, 'departureCity', e.target.value)}
                  />
                </Form.Item>
              </Col>
              <Col span={6}>
                <Form.Item label="到达城市" required>
                  <Input
                    placeholder="请输入到达城市"
                    value={segment.arrivalCity}
                    onChange={(e) => updateSegment(index, 'arrivalCity', e.target.value)}
                  />
                </Form.Item>
              </Col>
              <Col span={5}>
                <Form.Item label="出发日期" required>
                  <DatePicker
                    style={{ width: '100%' }}
                    value={segment.departureDate ? dayjs(segment.departureDate) : null}
                    onChange={(date) => updateSegment(index, 'departureDate', date)}
                  />
                </Form.Item>
              </Col>
              <Col span={5}>
                <Form.Item label="返回日期">
                  <DatePicker
                    style={{ width: '100%' }}
                    value={segment.returnDate ? dayjs(segment.returnDate) : null}
                    onChange={(date) => updateSegment(index, 'returnDate', date)}
                  />
                </Form.Item>
              </Col>
              <Col span={2}>
                <Form.Item label="交通类型" required>
                  <Select
                    placeholder="选择"
                    value={segment.transportType}
                    onChange={(value) => updateSegment(index, 'transportType', value)}
                    options={transportTypeOptions}
                  />
                </Form.Item>
              </Col>
            </Row>

            <Divider style={{ margin: '16px 0' }} />

            <Title level={5}>费用明细</Title>
            <Row gutter={16}>
              <Col span={5}>
                <Form.Item label="交通费用">
                  <InputNumber
                    style={{ width: '100%' }}
                    placeholder="0.00"
                    prefix="¥"
                    min={0}
                    precision={2}
                    value={segment.transportAmount}
                    onChange={(value) => updateSegment(index, 'transportAmount', value)}
                    className={checkExceed(segment, 'transportAmount', segment.transportAmount || 0) ? 'exceed-amount' : ''}
                  />
                </Form.Item>
              </Col>
              <Col span={5}>
                <Form.Item label="住宿费用">
                  <InputNumber
                    style={{ width: '100%' }}
                    placeholder="0.00"
                    prefix="¥"
                    min={0}
                    precision={2}
                    value={segment.accommodationAmount}
                    onChange={(value) => updateSegment(index, 'accommodationAmount', value)}
                    className={checkExceed(segment, 'accommodationAmount', segment.accommodationAmount || 0) ? 'exceed-amount' : ''}
                  />
                </Form.Item>
              </Col>
              <Col span={5}>
                <Form.Item label="餐饮费用">
                  <InputNumber
                    style={{ width: '100%' }}
                    placeholder="0.00"
                    prefix="¥"
                    min={0}
                    precision={2}
                    value={segment.mealAmount}
                    onChange={(value) => updateSegment(index, 'mealAmount', value)}
                    className={checkExceed(segment, 'mealAmount', segment.mealAmount || 0) ? 'exceed-amount' : ''}
                  />
                </Form.Item>
              </Col>
              <Col span={5}>
                <Form.Item label="其他费用">
                  <InputNumber
                    style={{ width: '100%' }}
                    placeholder="0.00"
                    prefix="¥"
                    min={0}
                    precision={2}
                    value={segment.otherAmount}
                    onChange={(value) => updateSegment(index, 'otherAmount', value)}
                  />
                </Form.Item>
              </Col>
              <Col span={4}>
                <Form.Item label="小计">
                  <Text strong style={{ fontSize: 16, color: '#1890ff' }}>
                    ¥{calculateSegmentTotal(segment).toFixed(2)}
                  </Text>
                </Form.Item>
              </Col>
            </Row>
          </Card>
        ))}

        <Card className="amount-summary">
          <Row justify="space-between" align="middle">
            <Col>
              <Text>总金额：</Text>
              <Text className="total-amount">¥{calculateTotalAmount().toFixed(2)}</Text>
            </Col>
            <Col>
              <Button type="link" onClick={() => setPolicyModalVisible(true)}>
                查看差旅标准
              </Button>
            </Col>
          </Row>
        </Card>

        <Divider />

        <Card title="发票/票据上传">
          <Upload.Dragger {...uploadProps}>
            <p className="ant-upload-drag-icon">
              <UploadOutlined />
            </p>
            <p className="ant-upload-text">点击或拖拽文件到此处上传</p>
            <p className="ant-upload-hint">支持批量上传，支持 JPG、PNG、PDF 格式</p>
          </Upload.Dragger>

          {attachments.length > 0 && (
            <div style={{ marginTop: 16 }}>
              <Table
                dataSource={attachments}
                columns={attachmentColumns}
                rowKey="id"
                size="small"
                pagination={false}
              />
            </div>
          )}
        </Card>

        <Divider />

        <Row justify="end" gutter={16}>
          <Col>
            <Button
              size="large"
              icon={<SaveOutlined />}
              onClick={() => handleSave(true)}
              loading={loading}
            >
              保存草稿
            </Button>
          </Col>
          <Col>
            <Button
              type="primary"
              size="large"
              icon={<SendOutlined />}
              onClick={() => handleSave(false)}
              loading={loading}
            >
              提交申请
            </Button>
          </Col>
        </Row>
      </Form>

      <Modal
        title="差旅标准"
        open={policyModalVisible}
        onCancel={() => setPolicyModalVisible(false)}
        footer={null}
        width={800}
      >
        <Table
          dataSource={policies}
          loading={policiesLoading}
          rowKey="id"
          pagination={false}
          columns={[
            {
              title: '交通类型',
              dataIndex: 'transportType',
              key: 'transportType',
              render: (type: TransportType) => {
                const typeMap: Record<TransportType, string> = {
                  [TransportType.FLIGHT]: '飞机',
                  [TransportType.TRAIN]: '火车',
                  [TransportType.BUS]: '大巴',
                  [TransportType.TAXI]: '打车',
                  [TransportType.SELF_DRIVE]: '自驾',
                };
                return typeMap[type] || type;
              },
            },
            {
              title: '员工级别',
              dataIndex: 'employeeLevel',
              key: 'employeeLevel',
              render: (level: EmployeeLevel) => {
                const levelMap: Record<EmployeeLevel, string> = {
                  [EmployeeLevel.STAFF]: '员工',
                  [EmployeeLevel.MANAGER]: '经理',
                  [EmployeeLevel.DIRECTOR]: '总监',
                  [EmployeeLevel.VP]: 'VP',
                };
                return levelMap[level] || level;
              },
            },
            {
              title: '每日住宿上限',
              dataIndex: 'maxDailyAccommodation',
              key: 'maxDailyAccommodation',
              render: (value: number) => `¥${value.toFixed(2)}`,
            },
            {
              title: '每日餐饮上限',
              dataIndex: 'maxDailyMeal',
              key: 'maxDailyMeal',
              render: (value: number) => `¥${value.toFixed(2)}`,
            },
            {
              title: '交通上限',
              dataIndex: 'maxTransportAmount',
              key: 'maxTransportAmount',
              render: (value: number) => `¥${value.toFixed(2)}`,
            },
          ]}
        />
      </Modal>
    </div>
  );
};

export default ExpenseReportForm;
