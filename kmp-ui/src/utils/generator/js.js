import { titleCase } from "@/utils/index";
import { trigger } from "./config";
// 文件大小设置
const units = {
  KB: "1024",
  MB: "1024 / 1024",
  GB: "1024 / 1024 / 1024",
};
export function makeUpJs(conf, type) {
  conf = JSON.parse(JSON.stringify(conf));
  const dataList = [];
  const ruleList = [];
  const optionsList = [];
  const propsList = [];
  const methodList = [];
  const uploadVarList = [];
  conf.fields.forEach((el) => {
    buildAttributes(
      el,
      dataList,
      ruleList,
      optionsList,
      methodList,
      propsList,
      uploadVarList,
    );
  });
  const script = buildexport(
    conf,
    type,
    dataList.join("\n"),
    ruleList.join("\n"),
    optionsList.join("\n"),
    uploadVarList.join("\n"),
    propsList.join("\n"),
    methodList.join("\n"),
  );
  return script;
}
function buildAttributes(
  el,
  dataList,
  ruleList,
  optionsList,
  methodList,
  propsList,
  uploadVarList,
) {
  buildData(el, dataList);
  buildRules(el, ruleList);
  if (el.options && el.options.length) {
    buildOptions(el, optionsList);
    if (el.dataType === "dynamic") {
      const model = `${el.vModel}Options`;
      const options = titleCase(model);
      buildOptionMethod(`get${options}`, model, methodList);
    }
  }
  if (el.props && el.props.props) {
    buildProps(el, propsList);
  }
  if (el.action && el.tag === "el-upload") {
    uploadVarList.push(
      `
      // 上传请求路径
      const ${el.vModel}Action = ref('${el.action}')
      // 上传文件列表
      const ${el.vModel}fileList =  ref([])`,
    );
    methodList.push(buildBeforeUpload(el));
    if (!el["auto-upload"]) {
      methodList.push(buildSubmitUpload(el));
    }
  }
  if (el.children) {
    el.children.forEach((el2) => {
      buildAttributes(
        el2,
        dataList,
        ruleList,
        optionsList,
        methodList,
        propsList,
        uploadVarList,
      );
    });
  }
}
function buildData(conf, dataList) {
  if (conf.vModel === undefined) return;
  let defaultValue;
  if (typeof conf.defaultValue === "string" && !conf.multiple) {
    defaultValue = `'${conf.defaultValue}'`;
  } else {
    defaultValue = `${JSON.stringify(conf.defaultValue)}`;
  }
  dataList.push(`${conf.vModel}: ${defaultValue},`);
}
function buildRules(conf, ruleList) {
  if (conf.vModel === undefined) return;
  const rules = [];
  if (trigger[conf.tag]) {
    if (conf.required) {
      const type = Array.isArray(conf.defaultValue) ? "type: 'array'," : "";
      let message = Array.isArray(conf.defaultValue)
        ? `请至少选择一个${conf.vModel}`
        : conf.placeholder;
      if (message === undefined) message = `${conf.label}不能为空`;
      rules.push(
        `{ required: true, ${type} message: '${message}', trigger: '${
          trigger[conf.tag]
        }' }`,
      );
    }
    if (conf.regList && Array.isArray(conf.regList)) {
      conf.regList.forEach((item) => {
        if (item.pattern) {
          rules.push(
            `{ pattern: new RegExp(${item.pattern}), message: '${
              item.message
            }', trigger: '${trigger[conf.tag]}' }`,
          );
        }
      });
    }
    ruleList.push(`${conf.vModel}: [${rules.join(",")}],`);
  }
}
function buildOptions(conf, optionsList) {
  if (conf.vModel === undefined) return;
  if (conf.dataType === "dynamic") {
    conf.options = [];
  }
  const str = `const ${conf.vModel}Options = ref(${JSON.stringify(conf.options)})`;
  optionsList.push(str);
}
function buildOptionMethod(methodName, model, methodList) {
  const str = `function ${methodName}() {
    // 发起请求获取数据
    ${model}.value
  }`;
  methodList.push(str);
}
function buildProps(conf, propsList) {
  if (conf.dataType === "dynamic") {
    conf.valueKey !== "value" && (conf.props.props.value = conf.valueKey);
    conf.labelKey !== "label" && (conf.props.props.label = conf.labelKey);
    conf.childrenKey !== "children" &&
      (conf.props.props.children = conf.childrenKey);
  }
  const str = `
  // props设置
  const ${conf.vModel}Props = ref(${JSON.stringify(conf.props.props)})`;
  propsList.push(str);
}
function buildBeforeUpload(conf) {
  const unitNum = units[conf.sizeUnit];
  let rightSizeCode = "";
  let acceptCode = "";
  const returnList = [];
  if (conf.fileSize) {
    rightSizeCode = `let isRightSize = file.size / ${unitNum} < ${conf.fileSize}
    if(!isRightSize){
      proxy.$modal.msgError('文件大小超过${conf.fileSize}${conf.sizeUnit}')
    }`;
    returnList.push("isRightSize");
  }
  if (conf.accept) {
    acceptCode = `let isAccept = new RegExp('${conf.accept}').test(file.type)
    if(!isAccept){
      proxy.$modal.msgError('应该选择${conf.accept}类型的文件')
    }`;
    returnList.push("isAccept");
  }
  const str = `
  function ${conf.vModel}BeforeUpload(file) {
    ${rightSizeCode}
    ${acceptCode}
    return ${returnList.join("&&")}
  }`;
  return returnList.length ? str : "";
}
function buildSubmitUpload(conf) {
  const str = `function submitUpload() {
    this.$refs['${conf.vModel}'].submit()
  }`;
  return str;
}
function buildexport(
  conf,
  type,
  data,
  rules,
  selectOptions,
  uploadVar,
  props,
  methods,
) {
  let str = `
    const { proxy } = getCurrentInstance()
    const ${conf.formRef} = ref()
    const data = reactive({
      ${conf.formModel}: {
        ${data}
      },
      ${conf.formRules}: {
        ${rules}
      }
    })
    const {${conf.formModel}, ${conf.formRules}} = toRefs(data)
    ${selectOptions}
    ${uploadVar}
    ${props}
    ${methods}
  `;
  if (type === "dialog") {
    str += `
      // 弹窗设置
      const dialogVisible = defineModel()
      // 弹窗确认回调
      const emit = defineEmits(['confirm'])
      function onOpen(){
      }
      function onClose(){
        ${conf.formRef}.value.resetFields()
      }
      function close(){
        dialogVisible.value = false
      }
      function handelConfirm(){
        ${conf.formRef}.value.validate((valid) => {
          if (!valid) return
          // 提交表单
          close()
          // 回调父级组件
          emit('confirm')
        })
      }
    `;
  } else {
    str += `
    function submitForm() {
      ${conf.formRef}.value.validate((valid) => {
        if (!valid) return
        // 提交表单
      })
    }
    function resetForm() {
      ${conf.formRef}.value.resetFields()
    }
    `;
  }
  return str;
}
